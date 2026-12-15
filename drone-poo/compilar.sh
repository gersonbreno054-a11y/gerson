#!/bin/sh
rm -rf out
javac -encoding UTF-8 -d out src/drone/*.java teste/drone/*.java && echo "Compilado em out/"
