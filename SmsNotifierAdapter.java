public class SmsNotifierAdapter implements Notifier {

    private LegacyMessageSender legacySender;

    public SmsNotifierAdapter() {

        this.legacySender = new LegacyMessageSender();
    }

    @Override
    public void notifyUser(String user, String message) {
        legacySender.sendLegacyMessage("To " + user + ": " + message);
    }
}
