/**
 * This file is part of Server Essentials, licensed under the GNU General Public License v3.0.
 *
 * <p>Copyright (c) 2022 Wurmcraft
 */
package io.wurmatron.serveressentials.config;

public class GeneralConfig {

  public boolean testing;
  public int threads;
  public int maxChatBroadcastSize;

  public GeneralConfig(boolean testing, int threads, int maxChatBroadcastSize) {
    this.testing = testing;
    this.threads = threads;
    this.maxChatBroadcastSize = maxChatBroadcastSize;
  }

  public GeneralConfig() {
    this.testing = false;
    this.threads = 4;
    this.maxChatBroadcastSize = 256; // Default for Java
  }
}
