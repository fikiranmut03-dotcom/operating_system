# Group 4: Preemptive Priority CPU Scheduler

A Java Swing desktop application for visualizing preemptive priority CPU
scheduling. Smaller priority numbers represent higher priorities.

## Run in VS Code

Install a JDK (11 or later) and the **Extension Pack for Java** in VS Code.
Open this project folder, select **Terminal > New Terminal**, then run:

```powershell
javac Main.java
java Main
```

The application opens in a desktop window. If `java` or `javac` is not
recognized, install a JDK, add its `bin` folder to Windows `PATH`, and reopen
the terminal.

## Using the interface

- The process table starts empty; no sample values are loaded.
- Click **Add process** to create a blank row, then enter your own process ID,
  arrival time, burst time, and priority. The new row is blank intentionally.
- **Remove** deletes the selected row or rows.
- **Run scheduler** validates the table and displays per-process CT, TAT, and
  WT, average waiting and turnaround time, execution order, and a colored
  Gantt chart. A results window opens after each run; the same results also
  appear in the main window. Scroll the chart horizontally if needed.
- A smaller priority number is higher priority. Equal priorities use FCFS by
  arrival time; simultaneous arrivals are resolved in input order.
- Invalid IDs, numbers, negative arrival times, zero or negative burst times,
  negative priorities, and unsupported process counts are reported in the
  interface.

## Scheduling rules and formulas

The scheduler selects the highest-priority arrived process. At each arrival,
it checks again: a higher-priority process preempts the running process, whose
remaining burst is preserved. If no process is ready, the CPU is marked
`IDLE` until the next arrival.

- **CT (Completion Time):** time at which a process finishes.
- **TAT (Turnaround Time):** `CT - AT`.
- **WT (Waiting Time):** `TAT - BT`.
- **Average WT:** total waiting time divided by the number of processes.
- **Average TAT:** total turnaround time divided by the number of processes.

The Gantt chart uses half-open intervals `[start, end)`: the process runs from
the start time up to, but not including, the end time.

## Example input and expected results

To check the scheduler, click **Add process** three times and enter the
following example values:

| Process | Arrival | Burst | Priority |
| --- | ---: | ---: | ---: |
| P1 | 0 | 7 | 3 |
| P2 | 2 | 4 | 1 |
| P3 | 3 | 2 | 2 |

Expected execution order: `P1 -> P2 -> P3 -> P1`

| Process | CT | TAT | WT |
| --- | ---: | ---: | ---: |
| P1 | 13 | 13 | 6 |
| P2 | 6 | 4 | 0 |
| P3 | 8 | 5 | 3 |

Average waiting time is `3.00`; average turnaround time is `7.33`. P2
preempts P1 at time 2. P3 arrives while P2 is running, but has lower priority,
so P2 continues until it finishes at time 6. P3 runs next, followed by P1.

## Additional test scenarios

Enter these rows in the process table to test the scheduler:

**Equal priorities:** A `(0, 3, 2)`, B `(1, 2, 2)`, C `(1, 1, 2)`.
Expected order: `A -> B -> C`.

**CPU idle time:** A `(3, 2, 1)`, B `(8, 1, 0)`.
Expected order: `IDLE -> A -> IDLE -> B`.

**Higher-priority preemption:** A `(0, 6, 4)`, B `(2, 2, 1)`.
Expected intervals: `[0, 2): A`, `[2, 4): B`, `[4, 8): A`.

## Possible lecturer questions

1. **Why is this algorithm preemptive?** The scheduler rechecks priorities
   when processes arrive and can switch away from a running process.
2. **How are equal priorities resolved?** By FCFS arrival order; ties at the
   same arrival time follow the input row order.
3. **What happens to an interrupted process?** Its remaining burst is saved,
   and it resumes when selected again.
4. **How is idle time handled?** The scheduler records an `IDLE` chart segment
   and advances to the next arrival.
5. **Why is waiting time `TAT - BT`?** Turnaround time consists of execution
   and waiting time, so removing burst time leaves waiting time.
6. **What is one limitation?** Low-priority processes can starve if
   higher-priority processes keep arriving. Aging is one possible remedy.
