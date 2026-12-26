/*
 * This file is part of TabTPS, licensed under the MIT License.
 *
 * Copyright (c) 2020-2024 Jason Penilla
 * Copyright (c) 2026 MCbabel (Forge support)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package xyz.jpenilla.tabtps.mod.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.HandlerNames;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.checkerframework.checker.nullness.qual.NonNull;
import xyz.jpenilla.tabtps.common.User;
import xyz.jpenilla.tabtps.common.gui.GuiService;
import xyz.jpenilla.tabtps.mod.TabTPSMod;

public final class ModDialogs {
  public static final boolean SUPPORTED = true;
  private static final String CLICK_HANDLER = "tabtps_click";
  private final TabTPSMod platform;

  public ModDialogs(final TabTPSMod platform) {
    this.platform = platform;
  }

  private static Field field(final Class<?> owner, final Class<?> type) throws NoSuchFieldException {
    for (final Field field : owner.getDeclaredFields()) {
      if (field.getType() == type && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
        return field;
      }
    }
    throw new NoSuchFieldException(type.getName());
  }

  public void watchClicks(final @NonNull ServerPlayer player) {
    if (player.connection == null) {
      return;
    }
    try {
      final Field connectionField = field(ServerCommonPacketListenerImpl.class, Connection.class);
      connectionField.setAccessible(true);
      final Field channelField = field(Connection.class, Channel.class);
      channelField.setAccessible(true);
      final Channel channel = (Channel) channelField.get(connectionField.get(player.connection));
      if (channel == null || channel.pipeline().get(HandlerNames.PACKET_HANDLER) == null || channel.pipeline().get(CLICK_HANDLER) != null) {
        return;
      }
      final UUID uuid = player.getUUID();
      channel.pipeline().addBefore(HandlerNames.PACKET_HANDLER, CLICK_HANDLER, new ChannelInboundHandlerAdapter() {
        @Override
        public void channelRead(final ChannelHandlerContext context, final Object message) {
          if (message instanceof ServerboundCustomClickActionPacket packet && packet.id().toString().equals(GuiService.CLICK_ID)) {
            final String payload = packet.payload().map(Tag::toString).orElse("");
            ModDialogs.this.platform.server().execute(() -> {
              final ServerPlayer target = ModDialogs.this.platform.server().getPlayerList().getPlayer(uuid);
              if (target != null) {
                ModDialogs.this.platform.tabTPS().gui().click(ModDialogs.this.platform.userService().user(target), payload);
              }
            });
            return;
          }
          context.fireChannelRead(message);
        }
      });
    } catch (final ReflectiveOperationException | RuntimeException e) {
      this.platform.logger().warn("Failed to watch settings menu clicks", e);
    }
  }

  public void closeDialog(final @NonNull User<?> user) {
    final ServerPlayer player = ModGui.player(user);
    if (player != null) {
      this.platform.server().execute(() -> player.connection.send(ClientboundClearDialogPacket.INSTANCE));
    }
  }

  public void showDialog(final @NonNull User<?> user, final @NonNull String json) {
    final ServerPlayer player = ModGui.player(user);
    if (player == null) {
      return;
    }
    this.platform.server().execute(() -> {
      try {
        final RegistryOps<JsonElement> ops = this.platform.server().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        final Dialog dialog = Dialog.DIRECT_CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow();
        if (player.containerMenu instanceof ModGui.GuiMenu) {
          player.closeContainer();
        }
        player.openDialog(Holder.direct(dialog));
      } catch (final RuntimeException e) {
        this.platform.logger().warn("Failed to show the settings dialog", e);
      }
    });
  }
}
