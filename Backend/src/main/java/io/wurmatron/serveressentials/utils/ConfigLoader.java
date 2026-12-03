/**
 * This file is part of Server Essentials, licensed under the GNU General Public License v3.0.
 *
 * <p>Copyright (c) 2022 Wurmcraft
 */
package io.wurmatron.serveressentials.utils;

import static io.wurmatron.serveressentials.ServerEssentialsRest.LOG;
import static io.wurmatron.serveressentials.ServerEssentialsRest.SAVE_DIR;

import io.wurmatron.serveressentials.config.*;

import java.io.Console;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Properties;
import java.util.Scanner;
import me.grison.jtoml.impl.Toml;

/** Handles everything to do with config's (loading, saving, errors) */
public class ConfigLoader {

  /**
   * Called to load the main config
   *
   * @return Instance of config loaded, from config.toml with in the main SE directory
   */
  public static Config setupAndHandleConfig() throws IOException {
    Config config;
    File configFile = new File(SAVE_DIR + File.separator + "config.toml");
    if (SAVE_DIR.exists() && configFile.exists()) { // Existing
      Toml toml = Toml.parse(configFile);
      config = readConfigFromTOML(toml);
      if (config != null) {
        LOG.info("Loaded Config file '{}'", configFile.getAbsolutePath());
        Properties t = System.getProperties();
        if(System.getenv("DB_PASSWORD") != null &&!System.getenv("DB_PASSWORD").isEmpty()) {
          config.database.password = System.getenv("DB_PASSWORD");
          LOG.info("Loaded database password from Env Variable (Config is ignored)");
        }
        if(System.getenv("BOT_TOKEN") != null &&!System.getenv("BOT_TOKEN").isEmpty()) {
          config.database.password = System.getenv("BOT_TOKEN");
          LOG.info("Loaded discord bot token from Env Variable (Config is ignored)");
        }
        return config;
      } else {
        if (configFile.delete()) {
          LOG.info("Empty Config File, Deleting...");
          LOG.info("Attempting to recreate");
          setupAndHandleConfig();
        } else {
          LOG.error("Failed to delete {}'!", configFile.getAbsolutePath());
          throw new IOException("Failed to delete " + configFile.getAbsolutePath() + "'!");
        }
      }
      LOG.error("Unable to access / load config file ('config.json')");
    } else { // New Config
      // Make sure config dir exists
      if (!SAVE_DIR.exists() && !SAVE_DIR.mkdirs()) {
        LOG.error("Failed to create dir '{}'", SAVE_DIR.getAbsolutePath());
        throw new IOException("Failed to create dir '" + SAVE_DIR.getAbsolutePath() + "'");
      }
      // Create and save new instance
      config = askForConfiguration(new Config());
      String toml = FileUtils.toString(config, "toml");
      Files.write(
          configFile.toPath(),
          toml.getBytes(StandardCharsets.UTF_8),
          StandardOpenOption.CREATE_NEW,
          StandardOpenOption.WRITE);
      LOG.info("Default config created at '{}'", configFile.getAbsolutePath());
      return config;
    }
    return null;
  }

  private static final Scanner SCANNER = new Scanner(System.in);

  private static Config askForConfiguration(Config config) {
    System.out.println(
            "New installation detected, if not, copy the config.toml and /internal from your previous installation.");
    System.out.println();
    System.out.println("- General Setup");
    config.server.host = askQuestion("IP used to host the API from", "localhost", false);
    boolean set = false;
    while (!set) {
      try {
        config.server.port = Integer.parseInt(askQuestion("Port to run the API on", "8080", false));
        set = true;
      } catch (NumberFormatException e) {
        System.out.println("Invalid Port, Must be a number!");
      }
    }
    // Configure database part of config
    System.out.println();
    System.out.println("- Database Setup");
    config.database.connector = askQuestion("What type of database 'postgresql', 'mysql'", "mysql", false);
    config.database.host =
            askQuestion(
                    "IP / domain to connect to the {NAME} database"
                            .replaceAll(
                                    "\\{NAME}", config.database.connector.equals("mysql") ? "mysql" : "postgres"),
                    "localhost", false);
    set = false;
    while (!set) {
      try {
        config.database.port =
                Integer.parseInt(
                        askQuestion(
                                "Port to connect to the database",
                                config.database.connector.equalsIgnoreCase("mysql") ? "3306" : "5432", false));
        set = true;
      } catch (NumberFormatException e) {
        System.out.println("Invalid Port, Must be a number!");
      }
    }
    config.database.database = askQuestion("Name of the database to use", "server-essentials", false);
    config.database.username =
            askQuestion("Username to connect to the database", "serveressentials", false);
    if (System.getProperty("DB_PASSWORD") == null || System.getProperty("DB_PASSWORD").isEmpty()) {
    config.database.password =
            askQuestion(
                    "Password for {USER} on the database".replaceAll("\\{USER}", config.database.username),
                    "", true);
    System.out.println("Setting password as an env variable is suggested. (\"DB_PASSWORD\")");
    } else  {
      config.database.password = "**********";
      System.out.println("Loaded password from Env Variable (" + System.getProperty("DB_PASSWORD") +")");
    }
    System.out.println();
    System.out.println("- Discord Bot Setup");
    if (System.getProperty("BOT_TOKEN") == null || System.getProperty("BOT_TOKEN").isEmpty()) {
      config.discord.token = askQuestion("Token used by the bot to connect to discord", "",true);
      System.out.println("Setting token as an env variable is suggested. (\"DB_PASSWORD\")");
    } else  {
      config.discord.token = "**********";
      System.out.println("Loaded token from Env Variable");
    }
    config.discord.verifiedRankID =
        askQuestion("ID of the rank to give to users upon verification", "", false);
    return config;
  }

  public static String askQuestion(String question, String defaultVal, boolean hiddenText) {
    String nextLine = null;
    if(hiddenText) {
      if(System.console() != null) {
        System.out.println("*** Hidden Input Enabled ***");
        nextLine = new String(System.console().readPassword(question + " (" + defaultVal + ") > "));
      } else {
        System.out.println("*** No Console Detected, Unable to hide input ***");
        return askQuestion(question,defaultVal,false);
      }
    } else {
      System.out.print(question + " (" + defaultVal + ") > ");
      nextLine = SCANNER.nextLine();
    }
    if (nextLine == null || nextLine.isEmpty()) {
      return defaultVal;
    }
    return nextLine;
  }

  /**
   * Load a config from a instance of toml
   *
   * @param toml instance of toml get collect the data from
   * @return instance of the config, created from the toml instance
   * @see Toml#parse(File)
   */
  private static Config readConfigFromTOML(Toml toml) {
    try {
      // Read Database
      DatabaseConfig dbConfig =
          new DatabaseConfig(
              toml.getString("config.database.username"),
              toml.getString("config.database.password"),
              Math.toIntExact(toml.getLong("config.database.port")),
              toml.getString("config.database.host"),
              toml.getString("config.database.database"),
              toml.getString("config.database.sqlParams"),
              toml.getString("config.database.connector"));
      GeneralConfig generalConfig =
          new GeneralConfig(
              toml.getBoolean("config.general.testing"),
              Math.toIntExact(toml.getLong("config.general.threads")), Math.toIntExact(toml.getLong("config.general.maxChatBroadcastSize")));
      ServerConfig sererConfig =
          new ServerConfig(
              Math.toIntExact(toml.getLong("config.server.port")),
              toml.getString("config.server.host"),
              toml.getString("config.server.corosOrigins"),
              toml.getLong("config.server.requestTimeout"),
              toml.getBoolean("config.server.forceLowercase"),
              toml.getBoolean("config.server.swaggerEnabled"),
              Math.toIntExact(toml.getLong("config.server.cacheTime")),
              Math.toIntExact(toml.getLong("config.server.cleanupInterval")));
      DiscordConfig discordConfig =
          new DiscordConfig(
              toml.getString("config.discord.token"),
              toml.getMap("config.discord.channelMap"),
              toml.getString("config.discord.verifiedRankID"));
      return new Config(generalConfig, dbConfig, sererConfig, discordConfig);
    } catch (Exception e) {
      e.printStackTrace();
      LOG.error("Failed to read toml config file");
      LOG.error(e.getMessage());
    }
    return null;
  }
}
