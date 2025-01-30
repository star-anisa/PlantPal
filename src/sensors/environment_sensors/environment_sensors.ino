#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <FirebaseClient.h>
#include <DFRobot_DHT11.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include "Adafruit_TSL2591.h"
#include <secrets.h> // file containing the secrets, not pushed to gitlab, you will need to make one, also will be added to gitlab secrets for cicd pipeline 

#define AOUT_PIN 34
DFRobot_DHT11 DHT;
#define DHT11_PIN 4
Adafruit_TSL2591 tsl = Adafruit_TSL2591(2591);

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
  analogSetAttenuation(ADC_11db);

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

  // light sensor
  tsl.begin();
  tsl.setGain(TSL2591_GAIN_LOW);    // 1x gain (bright light)
  tsl.setTiming(TSL2591_INTEGRATIONTIME_300MS);

}

void loop() {
  if(app.ready() && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
    sendDataPrevMilis = millis();
    DHT.read(DHT11_PIN);
    float temperatureC = DHT.temperature;
    float humidity =  DHT.humidity;

    if(Database.set<float>(client, "Sensors/temperatureData", temperatureC)){
      Serial.print("Temperature: "); Serial.print(temperatureC); Serial.print(" °C");
      Serial.println("- successfully stored");
    } else {
      Serial.println("FAILED: Temp");
    }

    if(Database.set<float>(client, "Sensors/humidityData", humidity)){
      Serial.print("Humidity: "); Serial.print(humidity);
      Serial.println("- successfully stored");
    } else {
      Serial.println("FAILED: Humidity");
    }
    
    int soilMoistureValue = analogRead(AOUT_PIN); // read the analog value from sensor (soil moisture) TODO callibrate 
    if(Database.set<int>(client, "Sensors/soilMoistureData", soilMoistureValue)){
      Serial.print("Soil Moisture Analog Reading: "); Serial.print(soilMoistureValue);
      Serial.println("- successfully stored");
    } else {
        Serial.println("FAILED: soil");
    }

    uint32_t lum = tsl.getFullLuminosity();
    uint16_t ir, full;
    ir = lum >> 16;
    full = lum & 0xFFFF;
    int luxValue = tsl.calculateLux(full, ir);
    if(Database.set<int>(client, "Sensors/luxData", luxValue)){
      Serial.print("Lux Level: "); Serial.print(luxValue);
      Serial.println("- successfully stored");
    } else {
        Serial.println("FAILED: lux");
      }
  }
}


// TODO sensor takes a while to stabilise when there is a change in temp will need to find a way to only show the user the temp once it has become stable (eg if past 5 values are the same, or if get an average of past x values, )
// TODO send data to firebase, send to correct users account (possibly use bluetooth to connect users phone and microcontroller or through firebase auth)
// Connect other sensors
// Allow user to dynamically calibrate sensors 