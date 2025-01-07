#include <OneWire.h>
#include <DallasTemperature.h>
#include <WiFi.h>
<<<<<<< HEAD
#include <WiFiClientSecure.h>
#include <FirebaseClient.h>
// #include "addons/TokenHelper.h"
// #include "addons/RTDBHelper.h"
=======
#include <Firebase_ESP_Client.h>
#include "addons/TokenHelper.h"
#include "addons/RTDBHelper.h"
>>>>>>> 1da3239... Sending temperature sensor data to firebase
#include <secrets.h> // file containing the secrets, not pushed to gitlab, you will need to make one, also will be added to gitlab secrets for cicd pipeline 

#define ONE_WIRE_BUS 4
OneWire oneWire(ONE_WIRE_BUS);
DallasTemperature sensors(&oneWire);

<<<<<<< HEAD
WiFiClientSecure ssl;
DefaultNetwork network;
AsyncClientClass client(ssl, getNetwork(network));

FirebaseApp app;
RealtimeDatabase Database;
AsyncResult result;
NoAuth noAuth;
=======
FirebaseData fbdo;
FirebaseAuth auth;
FirebaseConfig config;
>>>>>>> 1da3239... Sending temperature sensor data to firebase

unsigned long sendDataPrevMilis = 0;
bool signupOK = false;

<<<<<<< HEAD
void printError(int code, const String &msg)
{
    Firebase.printf("Error, msg: %s, code: %d\n", msg.c_str(), code);
}

=======
>>>>>>> 1da3239... Sending temperature sensor data to firebase
void setup() {
  Serial.begin(115200);

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD); // how to configure this when using in app (will have to figure out how the user can choose a wifi and type in its password) also need to figure out how this would work in cicd pipeline, as esp32 and sensors cannot be connected (may have to just mock data )
  Serial.println("Connecting to wifi");
  while(WiFi.status() != WL_CONNECTED){
    Serial.println(".");
    delay(300);
  }
  Serial.print("Connected with IP: ");
  Serial.println(WiFi.localIP());
  Serial.println();
<<<<<<< HEAD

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

=======
  
  config.api_key = API_KEY;
  config.database_url = DATABASE_URL;
  if(Firebase.signUp(&config, &auth, USER_EMAIL, USER_PASSWORD)){ // empty string is for anonymous user sign up, every time esp connects, it will create a new anonymous user (TODO figure out a way to get this auth working on a per user basis in app)
    Serial.println("signUp OK");
    signupOK = true;
  } else {
    Serial.printf("%s\n", config.signer.signupError.message.c_str());
  }

  config.token_status_callback = tokenStatusCallback;
  Firebase.begin(&config, &auth);
  Firebase.reconnectWiFi(true);
>>>>>>> 1da3239... Sending temperature sensor data to firebase
  sensors.begin();
}

void loop() {
<<<<<<< HEAD
  if(app.ready() && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
=======
  if(Firebase.ready() && signupOK && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
>>>>>>> 1da3239... Sending temperature sensor data to firebase
    sendDataPrevMilis = millis();
    sensors.requestTemperatures();
  // Get the temperature in Celsius
    float temperatureC = sensors.getTempCByIndex(0);

    if (temperatureC != DEVICE_DISCONNECTED_C) {
<<<<<<< HEAD
      if(Database.set<float>(client, "Sensors/temperatureData", temperatureC)){
        Serial.print("Temperature: "); Serial.print(temperatureC); Serial.print(" °C");
        Serial.println("- successfully stored");
      } else {
        Serial.println("FAILED: ");
=======
      if(Firebase.RTDB.setFloat(&fbdo, "Sensors/temperatureData", temperatureC)){
        Serial.print("Temperature: "); Serial.print(temperatureC); Serial.print(" °C");
        Serial.println("- successfully stored to " + fbdo.dataPath() + " (" + fbdo.dataType() + ")");
      } else {
        Serial.println("FAILED: " + fbdo.errorReason());
>>>>>>> 1da3239... Sending temperature sensor data to firebase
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