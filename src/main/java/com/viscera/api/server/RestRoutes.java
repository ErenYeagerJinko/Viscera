package com.viscera.api.server;

/**
 * Every route of the REST API, relative to {@link ApiServer#CONTEXT_PATH}.
 *
 * <p>Both the server and the client use these constants, so a path is only
 * written down once. Path parameters use Javalin's {@code {name}} syntax; the
 * client fills them in with {@link #path(String, String...)}.</p>
 *
 * <table>
 *   <caption>Route table</caption>
 *   <tr><th>Method</th><th>Path</th><th>Purpose</th></tr>
 *   <tr><td>GET</td><td>{@value #HEALTH}</td><td>readiness probe</td></tr>
 *   <tr><td>POST</td><td>{@value #RUNS}</td><td>start a run</td></tr>
 *   <tr><td>POST</td><td>{@value #RUN_COMMAND}</td><td>submit a command</td></tr>
 *   <tr><td>GET</td><td>{@value #RUN_STATE}</td><td>current view of a run</td></tr>
 *   <tr><td>POST</td><td>{@value #RUN_END}</td><td>end a run and record it ({@code ?completed=true|false})</td></tr>
 *   <tr><td>POST</td><td>{@value #RUN_SAVE}</td><td>save a run (profiles only)</td></tr>
 *   <tr><td>POST</td><td>{@value #RUN_RELIC}</td><td>choose a relic after a floor</td></tr>
 *   <tr><td>GET, POST</td><td>{@value #PROFILES}</td><td>list and create profiles</td></tr>
 *   <tr><td>PUT, DELETE</td><td>{@value #PROFILE}</td><td>rename and delete a profile</td></tr>
 *   <tr><td>POST</td><td>{@value #PROFILE_RESUME}</td><td>resume the saved run</td></tr>
 *   <tr><td>GET, PUT</td><td>{@value #PROFILE_SETTINGS}</td><td>settings</td></tr>
 *   <tr><td>GET</td><td>{@value #PROFILE_SETTINGS_EXPORT}</td><td>download settings</td></tr>
 *   <tr><td>POST</td><td>{@value #PROFILE_SETTINGS_IMPORT}</td><td>upload settings</td></tr>
 *   <tr><td>GET</td><td>{@value #PROFILE_HISTORY}</td><td>finished runs of a profile</td></tr>
 *   <tr><td>GET</td><td>{@value #HOST_STATS}</td><td>per-host statistics</td></tr>
 *   <tr><td>GET</td><td>{@value #LEADERBOARD}</td><td>top runs</td></tr>
 *   <tr><td>POST</td><td>{@value #ADMIN_LOGIN}</td><td>admin login, returns a token</td></tr>
 *   <tr><td>GET, PUT</td><td>{@value #ADMIN_CONTENT}</td><td>balance values (token)</td></tr>
 *   <tr><td>DELETE</td><td>{@value #ADMIN_PROFILE}</td><td>delete a profile (token)</td></tr>
 *   <tr><td>POST</td><td>{@value #ADMIN_PROFILE_RESET}</td><td>reset a profile's records (token)</td></tr>
 *   <tr><td>DELETE</td><td>{@value #ADMIN_RUN}</td><td>delete a run record (token)</td></tr>
 * </table>
 */
public final class RestRoutes {

    /** Readiness probe. */
    public static final String HEALTH = "/health";

    /** Start a run. */
    public static final String RUNS = "/runs";
    /** Submit a command to a run. */
    public static final String RUN_COMMAND = "/runs/{id}/command";
    /** Current view of a run. */
    public static final String RUN_STATE = "/runs/{id}/state";
    /** End a run and record its result. */
    public static final String RUN_END = "/runs/{id}/end";
    /** Save a run. */
    public static final String RUN_SAVE = "/runs/{id}/save";
    /** Choose a relic. */
    public static final String RUN_RELIC = "/runs/{id}/relic";

    /** List and create profiles. */
    public static final String PROFILES = "/profiles";
    /** Rename or delete one profile. */
    public static final String PROFILE = "/profiles/{id}";
    /** Resume a profile's saved run. */
    public static final String PROFILE_RESUME = "/profiles/{id}/resume";
    /** Read or update a profile's settings. */
    public static final String PROFILE_SETTINGS = "/profiles/{id}/settings";
    /** Download a profile's settings. */
    public static final String PROFILE_SETTINGS_EXPORT = "/profiles/{id}/settings/export";
    /** Upload a profile's settings. */
    public static final String PROFILE_SETTINGS_IMPORT = "/profiles/{id}/settings/import";
    /** Finished runs of a profile. */
    public static final String PROFILE_HISTORY = "/profiles/{id}/history";

    /** Per-host statistics. */
    public static final String HOST_STATS = "/stats/hosts";
    /** Top runs. */
    public static final String LEADERBOARD = "/leaderboard";

    /** Admin login. */
    public static final String ADMIN_LOGIN = "/admin/login";
    /** Admin log out. */
    public static final String ADMIN_LOGOUT = "/admin/logout";
    /** Balance values. */
    public static final String ADMIN_CONTENT = "/admin/content";
    /** Delete a profile as admin. */
    public static final String ADMIN_PROFILE = "/admin/profiles/{id}";
    /** Reset a profile's records as admin. */
    public static final String ADMIN_PROFILE_RESET = "/admin/profiles/{id}/reset";
    /** Delete a run record as admin. */
    public static final String ADMIN_RUN = "/admin/runs/{id}";

    /** Header that carries the admin token. */
    public static final String AUTH_HEADER = "Authorization";
    /** Prefix of the admin token in {@link #AUTH_HEADER}. */
    public static final String BEARER_PREFIX = "Bearer ";

    private RestRoutes() {
    }

    /**
     * Fills in the {@code {...}} parameters of a route, in order.
     *
     * <p>Example: {@code path(RUN_COMMAND, "abc")} gives {@code /runs/abc/command}.</p>
     *
     * @param route  one of the route constants
     * @param values parameter values, URL encoded by this method
     * @return the concrete path
     * @throws IllegalArgumentException if the number of values doesn't match the route
     */
    public static String path(String route, String... values) {
        StringBuilder result = new StringBuilder();
        int used = 0;
        int i = 0;
        while (i < route.length()) {
            char c = route.charAt(i);
            if (c == '{') {
                int end = route.indexOf('}', i);
                if (used >= values.length) {
                    throw new IllegalArgumentException("Missing value for " + route.substring(i, end + 1));
                }
                result.append(java.net.URLEncoder.encode(values[used++], java.nio.charset.StandardCharsets.UTF_8)
                        .replace("+", "%20"));
                i = end + 1;
            } else {
                result.append(c);
                i++;
            }
        }
        if (used != values.length) {
            throw new IllegalArgumentException("Too many values for " + route);
        }
        return result.toString();
    }
}
