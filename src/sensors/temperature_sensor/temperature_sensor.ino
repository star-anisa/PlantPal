#include <OneWire.h>
#include <DallasTemperature.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <FirebaseClient.h>
// #include "addons/TokenHelper.h"
// #include "addons/RTDBHelper.h"
#include <secrets.h> // file containing the secrets, not pushed to gitlab, you will need to make one, also will be added to gitlab secrets for cicd pipeline 

#define ONE_WIRE_BUS 4
#define AOUT_PIN 34
OneWire oneWire(ONE_WIRE_BUS);
DallasTemperature sensors(&oneWire);

WiFiClientSecure ssl;
DefaultNetwork network;
AsyncClientClass client(ssl, getNetwork(network));

FirebaseApp app;
RealtimeDatabase Database;
AsyncResult result;
NoAuth noAuth;

unsigned long sendDataPrevMilis = 0;
bool signupOK = false;

void printError(int code, const String &msg)
{
    Firebase.printf("Error, msg: %s, code: %d\n", msg.c_str(), code);
}

void setup() {
  Serial.begin(115200);

  // set the ADC attenuation to 11 dB (up to ~3.3V input) for soil moisture sensor
  // analogSetAttenuation(ADC_11db);

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD); // how to configure this when using in app (will have to figure out how the user can choose a wifi and type in its password) also need to figure out how this would work in cicd pipeline, as esp32 and sensors cannot be connected (may have to just mock data )
  Serial.println("Connecting to wifi");
  while(WiFi.status() != WL_CONNECTED){
    Serial.println(".");
    delay(300);
  }
  Serial.print("Connected with IP: ");
  Serial.println(WiFi.localIP());
  Serial.println();

  Firebase.printf("Firebase Client v%s\n", FIREBASE_CLIENT_VERSION);

  ssl.setInsecure();

  // Initialize the authentication handler.
  initializeApp(client, app, getAuth(noAuth));

  // Binding the authentication handler with your Database class object.
  app.getApp<RealtimeDatabase>(Database);

  // Set your database URL
  Database.url(DATABASE_URL);

  // In sync functions, we have to set the operating result for the client that works with the function.
  client.setAsyncResult(result);

  Serial.print("Set int... ");
  bool status = Database.set<int>(client, "/test/int", 12345);
  if (status)
    Serial.println("ok");
  else
    printError(client.lastError().code(), client.lastError().message());

  sensors.begin();
}

void loop() {
  if(app.ready() && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
    sendDataPrevMilis = millis();
    sensors.requestTemperatures();
  // Get the temperature in Celsius
    float temperatureC = sensors.getTempCByIndex(0);
    int value = analogRead(AOUT_PIN); // read the analog value from sensor (soil moisture) TODO callibrate 
    Serial.print("Moisture value: ");
    Serial.println(value);

    if (temperatureC != DEVICE_DISCONNECTED_C) {
      if(Database.set<float>(client, "Sensors/temperatureData", temperatureC)){
        Serial.print("Temperature: "); Serial.print(temperatureC); Serial.print(" °C");
        Serial.println("- successfully stored");
      } else {
        Serial.println("FAILED: ");
      }
    } else {
      Serial.println("Error: Sensor not found!");
    }
  }
}


// TODO sensor takes a while to stabilise when there is a change in temp will need to find a way to only show the user the temp once it has become stable (eg if past 5 values are the same, or if get an average of past x values, )
// TODO send data to firebase, send to correct users account (possibly use bluetooth to connect users phone and microcontroller or through firebase auth)
// Connect other sensors
// Allow user to dynamically calibrate sensors 