#!/usr/bin/env gnuplot

set datafile separator ";"

# Read the sequential barnes_hut runtime from column 3.
stats "test.logs" using (stringcolumn(1) eq "barnes_hut" ? $3 : 1/0) nooutput
sequential_time = STATS_mean

set terminal pngcairo size 1200,800 enhanced
set output "speedup.png"

set title "Speedup Relative to Sequential barnes hut"
set xlabel "Threads"
set ylabel "Speedup \n T_{serial}/T_{parallel}"
set grid
set key top left
set xrange [1:32]
set yrange [0:*]
set xtics (1, 2, 4, 8, 16, 32)
set pointsize 1.5

plot \
    "< awk -F';' '$1 == \"atomics\"' test.logs" using 2:(sequential_time / $3) \
        with linespoints linewidth 3 pointtype 7 title "atomics", \
    "< awk -F';' '$1 == \"locks\"' test.logs" using 2:(sequential_time / $3) \
        with linespoints linewidth 3 pointtype 5 title "locks", \
    x with lines linewidth 2 dashtype 2 title "ideal linear speedup"

set output