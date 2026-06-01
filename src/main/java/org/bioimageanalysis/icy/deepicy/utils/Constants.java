package org.bioimageanalysis.icy.deepicy.utils;

import java.io.InputStream;
import java.util.Properties;

public class Constants {

    public static String url = "https://deepimagej.github.io/deepimagej/";
    public static String DEEPICY_VERSION = getVersion();
    public static String DEEPICY_NAME = "deepIcy";

    private static String getVersion() {
        try (InputStream input = Constants.class.getResourceAsStream("/.deepicy_properties")) {
            Properties prop = new Properties();
            prop.load(input);
            return prop.getProperty("version");
        }
        catch (Exception | Error ex) {
            return "unknown";
        }
    }

}
