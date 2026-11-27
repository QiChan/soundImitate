cmake_minimum_required(VERSION 3.22)
project(SoundImitateVsOmni LANGUAGES C CXX)
set(CMAKE_CXX_STANDARD 17)
# Expected (provided by build.sh):
#   -DOMNI_SOURCE=<path to fetched omnivoice.cpp source tree>
#   -DOMNI_BUILD=<path to the omnivoice-core build dir>

add_library(vs_omni SHARED src/omni.cpp)

target_include_directories(vs_omni PRIVATE "${OMNI_SOURCE}/src")

file(GLOB_RECURSE libs "${OMNI_BUILD}/*.a" "${OMNI_BUILD}/**/*.a")
if(NOT libs)
  message(FATAL_ERROR "No static libraries found under ${OMNI_BUILD} — build omnivoice-core first")
endif()

# Static archives listed via target_link_libraries get linked as a whole;
# the group flag lets libs depend on each other without ordering mistakes.
target_link_libraries(vs_omni PRIVATE -Wl,--start-group ${libs} -Wl,--end-group android log)

target_link_options(vs_omni PRIVATE -Wl,--exclude-libs,ALL -Wl,-Bsymbolic -Wl,-z,max-page-size=16384)
target_compile_options(vs_omni PRIVATE -fvisibility=hidden)
