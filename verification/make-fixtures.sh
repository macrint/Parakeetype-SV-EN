#!/usr/bin/env bash
set -euo pipefail
mkdir -p fixtures
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
write_clip() {
    espeak-ng -v "$1" -s 145 -w "$scratch/$1.wav" "$2"
    ffmpeg -loglevel error -n -i "$scratch/$1.wav" -ac 1 -ar 16000 -c:a pcm_s16le "fixtures/$1.wav"
}
write_clip en "Hello, my name is Anna and I live in London. Today is Friday and the weather is very nice."
write_clip sv "Hej, jag heter Anna och jag bor i Stockholm. Idag är det fredag och jag ska åka till Göteborg med tåget."
