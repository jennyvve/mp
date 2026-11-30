set datafile separator ";"
set xlabel "# Threads"
set ylabel "Time (seconds)"
set title "Execution time by thread count"
set key bottom right
set grid
set xtics (1, 2, 4, 8, 16, 32)


stats "test.logs" using (stringcolumn(1) eq "barnes_hut" ? $3 : 1/0) \
    nooutput
barnes_time = STATS_mean / 1000.0

set terminal pngcairo size 1000,700 enhanced
set output "benchmark.png"

# Replace "test.logs" with your data file.
plot \
     "< awk -F';' '$1 == \"atomics\"' test.logs" using 2:($3 / 1000.0) \
        with linespoints linewidth 2 pointtype 7 title "atomics", \
    "< awk -F';' '$1 == \"locks\"' test.logs" using 2:($3 / 1000.0) \
        with linespoints linewidth 2 pointtype 5 title "locks", \
    barnes_time with lines dashtype 2 linewidth 2 title "sequential reference"

set output