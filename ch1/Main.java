

public class Main {
  public static void main(String[] args) {
    Table table = new Table();
    for (int i = 0; i < 5; i++) {
      Philosopher obj = new Philosopher(i + 1);
      Thread thread = new Thread(obj);
      thread.start();
    }
    System.out.println("This code is outside of the thread");
  }
}

//        1
//
//   5        2
//
//     4    3
//

public class Table {
  bool chopsticks[5];
  final int position_map[7] = {5, 1, 2, 3, 4, 5, 1};
  final int arm_map[2] = {-1, 1}

  enum Arm {
    LEFT = 0,
    RIGHT = 1,
  }

  bool grab_chopstick(int philosopher, Arm arm) {
    int position = position_map[philosopher + arm_map[arm]];
    if (!chopsticks[position]) {
      chopsticks[position] = true;
      return true;
    }

    return false;
  }

  void place_chopstick(int philosopher, Arm arm) {
    int position = position_map[philosopher + arm_map[arm]];
    chopsticks[position] = false;
  }
}

public class Philosopher extends Thread {
  int n;
  public Philosopher(int number) { n = number; }
  public void run() {
    System.out.println("Philosopher " + n + " is thinking.");
  }
}