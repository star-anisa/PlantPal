#include <OneWire.h>
#include <DallasTemperature.h>

// Data wire is connected to GPIO4 (change if using a different pin)
#define ONE_WIRE_BUS 4

OneWire oneWire(ONE_WIRE_BUS);

DallasTemperature sensors(&oneWire);

void setup() {
  Serial.begin(115200);
  Serial.println("DS18B20 Temperature Sensor");
  // pinMode(ONE_WIRE_BUS, INPUT);
  // Start the DS18B20 sensor
  sensors.begin();
}

void loop() {
  sensors.requestTemperatures();
  // Get the temperature in Celsius
  float temperatureC = sensors.getTempCByIndex(0);

  if (temperatureC != DEVICE_DISCONNECTED_C) {
    Serial.print("Temperature: ");
    Serial.print(temperatureC);
    Serial.println(" °C");
  } else {
    Serial.println("Error: Sensor not found!");
  }

  // 1 second delay
  delay(1000);
}


// TODO sensor takes a while to stabilise when there is a change in temp will need to find a way to only show the user the temp once it has become stable (eg if past 5 values are the same, or if get an average of past x values, )
// TODO send data to firebase, send to correct users account (possibly use bluetooth to connect users phone and microcontroller)
// Connect other sensors