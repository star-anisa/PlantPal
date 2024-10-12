# School of Computing &mdash; Year 4 Project Proposal Form

## SECTION A

|                     |                   |
|---------------------|-------------------|
|Project Title:       | Plant Pal         |
|Student 1 Name:      | Anisa Hoxha       |
|Student 1 ID:        | 21413586          |
|Student 2 Name:      | Malavika Shanker  |
|Student 2 ID:        | 20102232          |
|Project Supervisor:  | Hyowon Lee        |


## SECTION B

### Introduction

The project aims to help with plant care with the help of A.R, IoT and a little bit of M.L. The app will allow users to make individual plant diary accounts, where it automates tracking of plants key vitals via Arduino , track diseases, care calendars etc. This is meant to make caring for indoor plants a lot easier.

### Outline

The project will be a mobile application which combines the following:

IoT(Arduino): This will get the real time environmental data of the plants vitals.

A.R: This visualisation will be used to display vitals in the camera.

APIs: For data that is not being collected via Arduino, API's will be used - such as disease identification.

M.L: This will be used to get recognise the plants positioning in the camera and to examine pixels.

### Background

> Where did the ideas come from?

### Achievements
The following provides an order of priority for the parts of the project that we wish to complete

#### High
- **Plant Identification via Image API**: The app will allow users to point their phone at a plant, and through the integration of a plant identification API, it will recognize the plant species, its specific care requirements and optimal environmental conditions.
- **AR Component Coordinates Found via ML**: The positioning of the AR components on the screen will be found using an ML model identifying a bounding box around the plant.
- **Visualisation using AR**: AR components will be used to display plant information (identification, optimal environmental conditions) overlayed beside the plant.
#### Medium
- **Real-Time Environmental Tracking**: Monitoring of plant’s current environmental conditions using IoT, and comparing to required/optimal environmentals. The conditions to be measured are as follows:
	- Soil moisture level
	- Temperature
	- Sunlight/ UV levels new diagram
#### Low
- **Plant Health Assessment via Image API**: Users can gain health information about their plant if it is unhealthy, find probable causes of the plant’s ill health, and acquire different types of treatments and preventative measures.
- **NDVI (Normalised Difference Vegetation Index)**: Analysis of plant health by analysing the reflectance of light in the near-infrared range. This can be approximated using a phone camera, with some image processing.
Healthy plants absorb most of the red light (for photosynthesis) and reflect much of the near-infrared (NIR) light.
Stressed or unhealthy plants, on the other hand, reflect more red light and less NIR light because they have less chlorophyll and less healthy cellular structure.

Users will primarily be indoor plant owners, who are looking for a comprehensive and easily digestible way to address the needs of their plants


### Justification

This app will be aimed at simplifying plant care for beginners who are interested to get into this field but are wary due to certain complexities. These compelexities include but not limited to: 
- Too little sunglight.
- Too much sunlight.
- Too little water.
- Too much water.
- Not catching early signs of plant death.

We chose to use AR as it makes assessing your plants condition highly intuitive and visually engaging. AR allows us to visualise data, in a way that feels natural and integrated wwith the physical world.[1][2] 

It will also save a lot of user mental load trying to figure out where they are going wrong and why, while also providing personalised care information based on the type of plant.

The app is also extremely scalable.

The app will be particularly useful for beginner gardeners and/or indoor gardeners who want to assess the health of potted plants. The requirements of different indoor plants can vary greatly, and remembering the specifics of each plant can become difficult. The use of sensors to assess a plant's current condition compared to their required condition ensures that users can maintain healthy plants without constant manual effort. By providing an interactive and tech-enabled way to monitor and adjust plant care, the app will help users avoid common mistakes (like overwatering or exposing plants to too much direct sunlight) and ensure that their indoor plants thrive. It also saves users time and effort, as the app automatically tracks the necessary conditions for each plant, making plant care more accurate and enjoyable.

[1] https://www.mprise-agriware.com/blog/augmented-reality-in-horticulture-a-case-for-automation 
[2] https://hqsoftwarelab.com/solutions/ar-vr-in-agriculture/#:~:text=Augmented%20Reality%20for%20crop%20monitoring,Detecting%20plant%20pests

### Programming language(s)

- Kotlin (Android studio)
- Python (Arudino)

### Programming tools / Tech stack

> 

### Hardware
- Arduino
- Soil moisture sensor
- Sunlight/UV sensor
- Temperature sensor

### Learning Challenges

We have never dealth with the following before, therefore the challenge will be learning how to use them:
<u>Both of us</u>
- Kotlin
- Arduino and sensors

<u>Anisa</u>
- Android studio
- Firebase

<u>Malavika</u>
- Testing
- CI-CD pipelines

### Breakdown of work

> Clearly identify who will undertake which parts of the project.
>
> It must be clear from the explanation of this breakdown of work both that each student is responsible for
> separate, clearly-defined tasks, and that those responsibilities substantially cover all of the work required
> for the project.

#### Student 1

> *Student 1 should complete this section.*

#### Student 2

> *Student 2 should complete this section.*

## Example

> Example: Here's how you can include images in markdown documents...

<!-- Basically, just use HTML! -->

<p align="center">
  <img src="./res/cat.png" width="300px">
</p>

