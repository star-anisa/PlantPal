FROM openjdk:17-jdk-slim

# Install required packages
RUN apt-get update && \
    apt-get install -y \
    wget \
    tar \
    unzip \
    curl \
    lib32stdc++6 \
    lib32z1 \
	libx11-dev \
	libpulse0 \
	libgl1 \
	libnss3 \
	libxcomposite-dev \
	libxcursor1 \
	libasound2 \
    && rm -rf /var/lib/apt/lists/*

# Setup path as ANDROID_HOME for moving/exporting the downloaded sdk into it
ENV ANDROID_HOME=/opt/android-sdk
ENV ANDROID_COMPILE_SDK="34"
ENV ANDROID_BUILD_TOOLS="34.0.0"
ENV PATH="${PATH}:${ANDROID_HOME}/cmdline-tools/tools/bin:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/emulator"

RUN mkdir -p ${ANDROID_HOME}/cmdline-tools

RUN wget -O ${ANDROID_HOME}/cmdline-tools.zip \
    https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip && \
    unzip ${ANDROID_HOME}/cmdline-tools.zip -d ${ANDROID_HOME}/cmdline-tools && \
    mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/tools && \
    rm ${ANDROID_HOME}/cmdline-tools.zip

# Accept licesnses
RUN yes | sdkmanager --licenses && \
    sdkmanager \
    "platforms;android-${ANDROID_COMPILE_SDK}" \
    "platform-tools" \
    "build-tools;${ANDROID_BUILD_TOOLS}" \
	"emulator" \
    "system-images;android-${ANDROID_COMPILE_SDK};google_apis_playstore;x86_64"

# install AWS cli
RUN curl "https://awscli.amazonaws.com/awscli-exe-linux-x86_64.zip" -o "awscliv2.zip"
RUN unzip awscliv2.zip
RUN ./aws/install -i /usr/local/aws-cli -b /usr/local/bin