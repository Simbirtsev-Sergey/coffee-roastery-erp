package leti.coffeeroasteryerp.service;

public interface TemporaryPasswordNotifier {

    void send(String email, String login, String temporaryPassword);
}
