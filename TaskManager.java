public class TaskManager implements TaskService {

    private static TaskManager instance;

    private Task[] tasks = new Task[20];
    private int count = 0;

    private TaskManager() {

        System.out.println("TaskManager created (only once).");
    }

    public static TaskManager getInstance() {
        if (instance == null) {
            instance = new TaskManager();
        }
        return instance;
    }

    @Override
    public void addTask(Task task) {
        if (count == tasks.length) {
            System.out.println("Task list is full!");
            return;
        }
        tasks[count] = task;
        count++;
    }

    @Override
    public void deleteTask(int number) {
        if (number < 1 || number > count) {
            System.out.println("Invalid task number: " + number);
            return;
        }
        for (int i = number - 1; i < count - 1; i++) {
            tasks[i] = tasks[i + 1];
        }
        count--;
        tasks[count] = null;
    }

    public void markTaskDone(int number) {
        if (number < 1 || number > count) {
            System.out.println("Invalid task number: " + number);
            return;
        }
        tasks[number - 1].markDone();
    }

    public Task[] getTasksSnapshot() {
        return java.util.Arrays.copyOf(tasks, count);
    }

    @Override
    public void showTasks() {
        System.out.println("\n--- Tasks (" + count + ") ---");
        for (int i = 0; i < count; i++) {
            System.out.print((i + 1) + ") ");
            tasks[i].show();
        }
    }
}
