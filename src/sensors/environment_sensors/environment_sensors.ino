#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <FirebaseClient.h>
#include <DFRobot_DHT11.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_TSL2591.h>
#include <secrets.h> // file containing the secrets, not pushed to gitlab, you will need to make one, also will be added to gitlab secrets for cicd pipeline 

#define AOUT_PIN 34
#define MICROCONTROLLER_ID 1
String microcontrollerIDStr = String(MICROCONTROLLER_ID);
const int dryValue  = 3150;  // soil sensor value in air
const int wetValue = 1250;   // soil sensor value in water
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

void setup() {
  Serial.begin(115200);
  connectToWifi();
  connectToFirebase();
  configureSensors();
}

void loop() {
  if(app.ready() && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
    sendDataPrevMilis = millis();
    readTemp();
    readHumidity();
    readSoilMoisture();
    readLux();
  }
}

void readTemp() {
  DHT.read(DHT11_PIN);
  float temperatureC = DHT.temperature;
  String path = "Sensors/" + microcontrollerIDStr + "/temperatureData";
  if(Database.set<float>(client, path, temperatureC)){
    Serial.print("Temperature: "); Serial.print(temperatureC); Serial.print(" °C");
    Serial.println("- successfully stored");
  } else {
    Serial.println("FAILED: Temp");
  }
}

void readHumidity() {
  DHT.read(DHT11_PIN);
  float humidity =  DHT.humidity;
  String path = "Sensors/" + microcontrollerIDStr + "/humidityData";
  if(Database.set<float>(client, path, humidity)){
      Serial.print("Humidity: "); Serial.print(humidity);
      Serial.println("- successfully stored");
  } else {
    Serial.println("FAILED: Humidity");
  }
}

void readSoilMoisture() {
  int soilMoistureValue = analogRead(AOUT_PIN); // read the analog value from sensor (soil moisture)
  int soilMoisturePercent  = map(soilMoistureValue, dryValue, wetValue, 0, 100);

  String path = "Sensors/" + microcontrollerIDStr + "/soilMoistureData";
  if(Database.set<int>(client, path, soilMoisturePercent)){
    Serial.print("Soil Moisture Analog Reading: "); Serial.print(soilMoistureValue);
    Serial.print("Soil Moisture Percentage Reading: "); Serial.print(soilMoisturePercent);
    Serial.println("- successfully stored");
  } else {
    Serial.println("FAILED: soil");
  }
}

void readLux() {
  uint32_t lum = tsl.getFullLuminosity();
  uint16_t ir, full;
  ir = lum >> 16;
  full = lum & 0xFFFF;
  int luxValue = tsl.calculateLux(full, ir);
  String path = "Sensors/" + microcontrollerIDStr + "/luxData";

  if(Database.set<int>(client, path, luxValue)){
    Serial.print("Lux Level: "); Serial.print(luxValue);
    Serial.println("- successfully stored");
  } else {
    Serial.println("FAILED: lux");
  }
}

void connectToWifi() {
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD); // how to configure this when using in app (will have to figure out how the user can choose a wifi and type in its password) also need to figure out how this would work in cicd pipeline, as esp32 and sensors cannot be connected (may have to just mock data )
  Serial.println("Connecting to wifi");
  while(WiFi.status() != WL_CONNECTED){
    Serial.println(".");
    delay(300);
  }
  Serial.print("Connected with IP: ");
  Serial.println(WiFi.localIP());
  Serial.println();
  ssl.setInsecure();
}

void connectToFirebase() {
  Firebase.printf("Firebase Client v%s\n", FIREBASE_CLIENT_VERSION);

  // Initialize the authentication handler.
  initializeApp(client, app, getAuth(noAuth));

  // Binding the authentication handler with Database class object.
  app.getApp<RealtimeDatabase>(Database);

  Database.url(DATABASE_URL);

  // In sync functions, we have to set the operating result for the client that works with the function.
  client.setAsyncResult(result);
}

void configureSensors() {
  // set the ADC attenuation to 11 dB (up to ~3.3V input) for soil moisture sensor
  analogSetAttenuation(ADC_11db);

  // light sensor
  tsl.begin();
  tsl.setGain(TSL2591_GAIN_LOW);    // 1x gain (bright light)
  tsl.setTiming(TSL2591_INTEGRATIONTIME_300MS);
}

// TODO sensor takes a while to stabilise when there is a change in temp will need to find a way to only show the user the temp once it has become stable (eg if past 5 values are the same, or if get an average of past x values, )
// send to correct users account 
// Allow user to dynamically calibrate sensors 