#!/bin/bash

LOGS="./test.logs"
ITERATIONS=1000
TEST="galaxy20k.txt"

echo "iterations: ${ITERATIONS}" > ${LOGS}
echo "test: ${TEST}" >> ${LOGS}
RES=$(java -cp . src.barnes_hut.NBodyBH inputs/${TEST} reference_outputs/${TEST} ${ITERATIONS} 1 false | awk '{print $4}')
echo  "barnes_hut;1;${RES};0.0%" >> ${LOGS}

for i in 1 2 4 8 16 32 ; do
    RES=$(java -cp . src.atomics.NBodyBH inputs/${TEST}  outputs/${TEST}_${i} ${ITERATIONS} ${i} false | awk '{print $4}')
    ERR=$(java -cp . src.evaluation.PositionErrorEval reference_outputs/${TEST} outputs/${TEST}_${i} | awk '{print $4}')
    echo "atomics;${i};${RES};${ERR}" >> ${LOGS}
    RES=$(java -cp . src.locks.NBodyBH inputs/${TEST}  outputs/${TEST}_${i} ${ITERATIONS} ${i} false | awk '{print $4}')
    ERR=$(java -cp . src.evaluation.PositionErrorEval reference_outputs/${TEST} outputs/${TEST}_${i} | awk '{print $4}')
    echo "locks;${i};${RES};${ERR}" >> ${LOGS}
done