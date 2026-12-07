package dev.amc2002.parkplay.ui;

/**
 * What Home does each time it comes to the front. Home never closes itself to hand over to the sign-in screen: it
 * stays underneath, so the app always has a screen in front (car run 11: the car's media screen came up whenever
 * Home closed itself first).
 */
final class HomeFlow {
    enum Step { WAIT, SIGN_IN, FINISH, BUILD, REFRESH }

    private HomeFlow() {}

    /**
     * @param ready        the Stay signed in setting has been read (Home's first start is done)
     * @param signedIn     there is a sign-in (account token and server)
     * @param signInShown  Home already opened the sign-in screen and is back without a sign-in being made since
     * @param screenCurrent Home's screen was built for the sign-in there is now
     */
    static Step next(boolean ready, boolean signedIn, boolean signInShown, boolean screenCurrent) {
        if (!ready) return Step.WAIT;
        if (!signedIn) return signInShown ? Step.FINISH : Step.SIGN_IN;
        return screenCurrent ? Step.REFRESH : Step.BUILD;
    }
}
