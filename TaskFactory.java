public class TaskFactory {

    public Task createTask(String type, String title, String assignee) {
        if (type.equalsIgnoreCase("bug")) {
            return BugTask.create(title, assignee);
        } else if (type.equalsIgnoreCase("feature")) {
            return FeatureTask.create(title, assignee);
        } else {
            throw new IllegalArgumentException("Unknown task type: " + type);
        }
    }
}
