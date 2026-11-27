#!/bin/bash

if ! test -f reference_outputs_1000/saturnrings.txt  ; then
  java -cp . src.barnes_hut.NBodyBH inputs/saturnrings.txt reference_outputs_1000/saturnrings.txt 1000 1 false
fi

java -cp . src.locks.NBodyBH inputs/saturnrings.txt outputs/saturnrings.txt 1000 32 false
java -cp . src.evaluation.PositionErrorEval reference_outputs_1000/saturnrings.txt outputs/saturnrings.txt