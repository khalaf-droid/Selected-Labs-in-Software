public abstract class Task {
    private String title;
    private String assignee;
    private boolean done;

    public Task(String title, String assignee) {
        this.title = title;
        this.assignee = assignee;
        this.done = false;
    }

    public abstract String getType();

    public String getTitle() { return title; }
    public String getAssignee() { return assignee; }
    public boolean isDone() { return done; }

    public void setTitle(String title) { this.title = title; }
    public void setAssignee(String assignee) { this.assignee = assignee; }
    public void markDone() { this.done = true; }

    // Template Method: defines the fixed lifecycle for executing a task
    public final void execute() {
        start();
        performWork();
        markDone();
        onComplete();
    }

    private void start() {
        System.out.println("Starting [" + getType() + "] " + title
                + " (Assignee: " + assignee + ")");
    }

    protected abstract void performWork();

    // Optional hook for subclass-specific post-completion steps
    protected void onComplete() {
    }

    public void show() {
        String status = done ? "Done" : "Not done";
        System.out.println("[" + getType() + "] " + title
                + " | " + assignee + " | " + status);
    }
}
