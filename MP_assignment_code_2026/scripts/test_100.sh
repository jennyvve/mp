#!/bin/bash

if ! test -f reference_outputs_100/saturnrings.txt  ; then
  java -cp . src.barnes_hut.NBodyBH inputs/saturnrings.txt reference_outputs_100/saturnrings.txt 100 1 false
fi

java -cp . src.locks.NBodyBH inputs/saturnrings.txt outputs/saturnrings.txt 100 32 false
java -cp . src.evaluation.PositionErrorEval reference_outputs_100/saturnrings.txt outputs/saturnrings.txt