package br.com.plataforma.session;

import br.com.plataforma.login.model.User;

public class Session {

    private static User currentUser;

    private Session() {
    }

    public static void start(User user) {
        if (user == null) {
            throw new IllegalArgumentException(
                    "Não é possível iniciar uma sessão sem usuário."
            );
        }

        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isActive() {
        return currentUser != null;
    }

    public static void end() {
        currentUser = null;
    }
}
