/*
 * Copyright (c) 2010-2026. Institut Pasteur.
 *
 * This file is part of Icy.
 * Icy is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Icy is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Icy. If not, see <https://www.gnu.org/licenses/>.
 */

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
