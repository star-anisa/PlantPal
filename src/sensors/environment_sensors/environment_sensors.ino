#include <WiFiClientSecure.h>
#include <WiFiManager.h>
#include <FirebaseClient.h>
#include <DFRobot_DHT11.h>
#include <Wire.h>
#include <Adafruit_Sensor.h>
#include <Adafruit_TSL2591.h>
#include "time.h"
#include <secrets.h> // file containing the secrets, not pushed to gitlab, you will need to make one, also will be added to gitlab secrets for cicd pipeline 

//soil moisture sensor
#define AOUT_PIN 34
#define MICROCONTROLLER_ID 1
String microcontrollerIDStr = String(MICROCONTROLLER_ID);
const int dryValue  = 3253;  // soil sensor value in air
const int wetValue = 1250;   // soil sensor value in water
DFRobot_DHT11 DHT;
#define DHT11_PIN 18
Adafruit_TSL2591 tsl = Adafruit_TSL2591(2591);
const int ledPin = 19; // led is used to see when the esp32 is connected to internet successfully, if on its connected, if off its not connected

WiFiClientSecure ssl;
DefaultNetwork network;
AsyncClientClass client(ssl, getNetwork(network));

FirebaseApp app;
RealtimeDatabase Database;
AsyncResult result;
NoAuth noAuth;

unsigned long sendDataPrevMilis = 0;
bool signupOK = false;

const char* ntpServer = "pool.ntp.org";
const long  gmtOffset_sec = 0;
const int   daylightOffset_sec = 3600;

void setup() {
  Serial.begin(115200);
  configureSensors();
  connectToWifi();
  connectToFirebase();
  configTime(gmtOffset_sec, daylightOffset_sec, ntpServer);
}

void loop() {
  if(app.ready() && (millis() - sendDataPrevMilis > 5000 || sendDataPrevMilis == 0)){
    sendDataPrevMilis = millis();
    readTemp();
    readHumidity();
    readSoilMoisture();
    readLux();
    printLocalTime();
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
  int soilMoisturePercent = constrain(map(soilMoistureValue, dryValue, wetValue, 0, 100), 0, 100);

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
  WiFi.mode(WIFI_STA);
  WiFiManager wm;
  // wm.resetSettings(); // uncomment to forget previously saved wifi networks and passwords
  bool res;
  res = wm.autoConnect("AutoConnectAP"); // name of access point, no password set
  if(!res) {
        Serial.println("Failed to connect");
        digitalWrite (ledPin, LOW); // may not need this
        ESP.restart();
    } 
    else {
        //if you get here you have connected to the WiFi    
        Serial.println("connected yayyyyyyyyy!!");
        ssl.setInsecure();
        digitalWrite (ledPin, HIGH);
    }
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
  //tsl.setGain(TSL2591_GAIN_LOW);    // 1x gain (bright light)
  tsl.setGain(TSL2591_GAIN_MED);      // 25x gain
  //tsl.setGain(TSL2591_GAIN_HIGH);   // 428x gain
  
  tsl.setTiming(TSL2591_INTEGRATIONTIME_100MS);  // shortest integration time (bright light)
  // tsl.setTiming(TSL2591_INTEGRATIONTIME_200MS);
  // tsl.setTiming(TSL2591_INTEGRATIONTIME_300MS);
  // tsl.setTiming(TSL2591_INTEGRATIONTIME_400MS);
  // tsl.setTiming(TSL2591_INTEGRATIONTIME_500MS);
  // tsl.setTiming(TSL2591_INTEGRATIONTIME_600MS);  // longest integration time (dim light)

  // led for seeing if esp32 is connected to internet
  pinMode (ledPin, OUTPUT);
}

void printLocalTime(){
  struct tm timeinfo;
  if(!getLocalTime(&timeinfo)){
    Serial.println("Failed to obtain time");
    return;
  }

  char formattedTime[20]; // will be in the form dd-MM-yyyy HH:mm
  strftime(formattedTime, sizeof(formattedTime), "%d-%m-%Y %H:%M", &timeinfo);
  String path = "Sensors/" + microcontrollerIDStr + "/timestamp";
  if(Database.set<String>(client, path, formattedTime)){
    Serial.print("timestamp of: "); Serial.print(formattedTime);
    Serial.println("- successfully stored");
  } else {
    Serial.println("FAILED: time");
  }
}