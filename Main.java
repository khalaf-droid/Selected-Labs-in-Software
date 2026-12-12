public class Main {

    public static void main(String[] args) {
        if (args.length > 0 && "--cli".equalsIgnoreCase(args[0])) {
            runConsoleDemo();
            return;
        }
        TaskManagerGUI.launch();
    }

    public static void runConsoleDemo() {

        // 1) Singleton
        TaskManager m1 = TaskManager.getInstance();
        TaskManager m2 = TaskManager.getInstance();
        System.out.println("Same instance? " + (m1 == m2));

        // 2) Proxy (admin can delete, member cannot)
        TaskService admin = new TaskServiceProxy("Sara", true);
        TaskService member = new TaskServiceProxy("Omar", false);

        // 3) Factory
        TaskFactory factory = new TaskFactory();
        Task bug = factory.createTask("bug", "Fix login crash", "Ahmed");
        Task feature = factory.createTask("feature", "Add dark mode", "Hussein");

        admin.addTask(bug);
        admin.addTask(feature);

        Task bug2 = factory.createTask("bug", "Fix payment error", "Mohamed");
        admin.addTask(bug2);

        admin.showTasks();

        Notifier notifier = new SmsNotifierAdapter();
        m1.markTaskDone(1);
        notifier.notifyUser(bug.getAssignee(), "Task completed: " + bug.getTitle());

        member.deleteTask(2);
        admin.deleteTask(2);

        member.showTasks();

        // 4) Template Method
        System.out.println("\n--- Executing Tasks (Template Method) ---");
        bug2.execute();

        Task feature2 = factory.createTask("feature", "Export CSV report", "Sara");
        admin.addTask(feature2);
        feature2.execute();

        member.showTasks();
    }
}
