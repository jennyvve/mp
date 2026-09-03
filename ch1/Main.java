public class Main {
  public static void main(String[] args) {
    final int n = 24;
    Table table = new Table(n);
    Thread[] thread = new Thread[n];

    for (int i = 0; i < n; i++) {
      Philosopher obj = new Philosopher(i + 1, table);
      thread[i] = new Thread(obj);
      thread[i].start();
    }

    for (int i = 0; i < thread.length; i++) {
      try {
        thread[i].join();
      } catch (java.lang.Error e) {
        System.out.println(e);
        System.exit(0);
      } catch (InterruptedException e) {
        System.out.println(e);
      }
    }
  }
}

public class Table {
  boolean[] chopsticks;
  boolean[] eaten;
  int n;

  public Table(int nr_plates) {
    chopsticks = new boolean[nr_plates];
    eaten = new boolean[nr_plates];
    n = nr_plates;
  }

  public synchronized boolean grab_chopsticks(int philosopher) {
    int pos_left = philosopher - 1;
    int pos_right = (((pos_left + 1) >= n ? 0 : (pos_left + 1)));
    if (!chopsticks[pos_left] && !chopsticks[pos_right] && !eaten[pos_left]) {
      chopsticks[pos_left] = true;
      chopsticks[pos_right] = true;
      eaten[pos_left] = true;
      return true;
    }
    return false;
  }

  public synchronized void place_chopsticks(int philosopher) {
    int pos_left = philosopher - 1;
    int pos_right = (((pos_left + 1) >= n ? 0 : (pos_left + 1)));
    chopsticks[pos_left] = false;
    chopsticks[pos_right] = false;
    eaten[pos_right] = false;
  }
}

public class Philosopher extends Thread {
  int n;
  Table t;

  public Philosopher(int number, Table table) {
    n = number;
    t = table;
  }

  public void run() {
    long start = System.currentTimeMillis();
    long stop;

    while (true) {
      System.out.println("Philosopher " + n + " is thinking.");

      try {
        Thread.sleep(1000);
      } catch (InterruptedException e) {
        System.out.println(e);
      }

      while (!t.grab_chopsticks(n)) {
        stop = System.currentTimeMillis();

        long duration = (stop - start);
        if (duration > 5000) {
          throw new java.lang.Error("Philosopher " + n +
                                    " starved to death! Time to morn!");
        }
      }

      stop = System.currentTimeMillis();

      long duration = (stop - start);
      if (duration > 5000) {
        throw new java.lang.Error("Philosopher " + n +
                                  " starved to death! Time to morn!");
      }

      start = System.currentTimeMillis();

      System.out.println(
          "Philosopher " + n +
          " is eating, he was hungry, because he didnt eat for: " + duration +
          " ms.");
      try {
        Thread.sleep(1000);
      } catch (InterruptedException e) {
        System.out.println(e);
      }
      System.out.println("Philosopher " + n + " has eaten.");
      t.place_chopsticks(n);
    }
  }
}