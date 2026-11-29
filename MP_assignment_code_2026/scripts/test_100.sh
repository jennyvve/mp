#!/bin/bash

java -cp . src.barnes_hut.NBodyBH inputs/saturnrings.txt reference_outputs_100/saturnrings.txt 100 1 false
java -cp . src.atomics.NBodyBH inputs/saturnrings.txt outputs/saturnrings.txt 100 8 false
java -cp . src.evaluation.PositionErrorEval reference_outputs_100/saturnrings.txt outputs/saturnrings.txt