set -e
cd "$(dirname "$0")"
J=$(dirname $(dirname $(readlink -f $(which javac))))
Z="python3 -m ziglang cc -target arm-linux-musleabi -mcpu=cortex_a9 -mthumb -mfloat-abi=softfp -Oz -g0 -s -fno-unwind-tables -fno-asynchronous-unwind-tables -ffreestanding -fno-builtin -fPIC -nostdlib -shared"
mkdir -p build
$Z -Wl,-soname,libdl.so -Wl,--hash-style=sysv libdl.c -o build/libdl.so
$Z -Wl,-soname,libeppmap.so -Wl,--hash-style=sysv -Wl,-z,max-page-size=4096 -Wl,-z,defs -I include -I $J/include -I $J/include/linux map_jni.c -Wl,--no-as-needed build/libdl.so -o build/libeppmap.so
ls -l build/libeppmap.so
readelf -hdsW build/libeppmap.so | grep -E "Flags|NEEDED|TEXTREL|Java_|UND|RELRO|SONAME"
