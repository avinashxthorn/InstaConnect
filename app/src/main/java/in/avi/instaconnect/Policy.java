package in.avi.instaconnect;

final class Policy {
    static boolean reply(boolean fromInstagram, int inputs, boolean freeForm,
                         int semantic, CharSequence title) {
        return fromInstagram && inputs == 1 && freeForm &&
            (semantic == 1 || (semantic == 0 && "reply".equalsIgnoreCase(String.valueOf(title).trim())));
    }
    static boolean canSend(boolean active, boolean stopped, boolean authorized,
                           long now, long expires) {
        return active && !stopped && authorized && now < expires;
    }
    static boolean canApprove(boolean group, String shortcut, String personKey) {
        return !group && (present(shortcut) || present(personKey));
    }
    private static boolean present(String id) { return id != null && !id.trim().isEmpty(); }
}
