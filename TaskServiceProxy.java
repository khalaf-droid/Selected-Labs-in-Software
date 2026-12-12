public class TaskServiceProxy implements TaskService {

    private TaskManager manager;   // created only when needed
    private String userName;
    private boolean isAdmin;

    public TaskServiceProxy(String userName, boolean isAdmin) {
        this.userName = userName;
        this.isAdmin = isAdmin;
    }

    private TaskManager getManager() {
        if (manager == null) {
            manager = TaskManager.getInstance();
        }
        return manager;
    }

    @Override
    public void addTask(Task task) {
        System.out.println("[LOG] " + userName + " adds: " + task.getTitle());
        getManager().addTask(task);
    }

    @Override
    public void deleteTask(int number) {
        if (!isAdmin) {
            System.out.println("Access Denied! " + userName
                    + " cannot delete tasks.");
            return;
        }
        System.out.println("[LOG] " + userName + " deletes task " + number);
        getManager().deleteTask(number);
    }

    @Override
    public void showTasks() {

        getManager().showTasks();
    }
}
