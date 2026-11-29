#!/bin/bash

java -cp . src.barnes_hut.NBodyBH inputs/saturnrings.txt reference_outputs_1000/saturnrings.txt 1000 1 false
java -cp . src.locks.NBodyBH inputs/saturnrings.txt outputs/saturnrings.txt 1000 8 false
java -cp . src.evaluation.PositionErrorEval reference_outputs_1000/saturnrings.txt outputs/saturnrings.txt