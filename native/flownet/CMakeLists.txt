# libpulseflow.so: FlowNet-v2 optical flow (Photon camera's model) on the phone's CPU, for Pulse Camera's optional "AI alignment".
# Built by .github/workflows/flownet.yml and downloaded by the app on request; it is not part of the APK.
cmake_minimum_required(VERSION 3.18)
project(pulseflow CXX)
set(CMAKE_CXX_STANDARD 17)
find_package(ncnn REQUIRED)
# the three custom layers of the model, taken from Photon at the pinned commit by the workflow (layers/)
add_library(pulseflow SHARED pulseflow_jni.cpp layers/flownetupsample.cpp layers/flownetcorrlookup.cpp layers/flownetcorrfused.cpp)
target_include_directories(pulseflow PRIVATE layers)
# OpenMP loops run on ncnn's own small runtime (NCNN_SIMPLEOMP): no libomp, whose CPU-affinity probe crashed on some phones
target_compile_options(pulseflow PRIVATE -fopenmp -fno-rtti -fno-exceptions -O2 -fvisibility=hidden)
target_link_libraries(pulseflow ncnn log -static-libstdc++)
target_link_options(pulseflow PRIVATE -Wl,--gc-sections -Wl,-z,max-page-size=16384 -s)
