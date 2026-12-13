package com.example.smpphone.client;

import com.example.smpphone.net.PhoneRequest;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/** The phone. Four pages: home, notes, messages, pay. */
public class PhoneScreen extends Screen {
	private enum Page { HOME, NOTES, MESSAGES, PAY }

	private static final int W = 170;
	private static final int H = 250;
	private static final int NOTE_LINES = 5;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

	private PhoneData data;
	private Page page = Page.HOME;
	private final String[] noteLines = new String[NOTE_LINES];
	private String toText = "";
	private String messageText = "";
	private String amountText = "";
	private String toast = "";
	private long toastUntil;
	private int px;
	private int py;

	public PhoneScreen(PhoneData data) {
		super(Text.literal("Phone"));
		this.data = data;
		String[] parts = data.notes().split("\n", -1);
		for (int i = 0; i < NOTE_LINES; i++) {
			noteLines[i] = i < parts.length ? parts[i] : "";
		}
		setToast(data.toast());
	}

	/** Called on the client thread whenever the server sends fresh phone data. */
	public static void receive(MinecraftClient client, boolean open, PhoneData data) {
		if (client.currentScreen instanceof PhoneScreen screen) {
			screen.data = data;
			screen.setToast(data.toast());
		} else if (open) {
			client.setScreen(new PhoneScreen(data));
		}
	}

	private void setToast(String text) {
		if (text != null && !text.isEmpty()) {
			toast = text;
			toastUntil = System.currentTimeMillis() + 4000;
		}
	}

	// ------------------------------------------------------------ layout

	@Override
	protected void init() {
		rebuild();
	}

	private void rebuild() {
		clearChildren();
		px = (width - W) / 2;
		py = (height - H) / 2;
		int x = px + 8;
		int w = W - 16;

		switch (page) {
			case HOME -> {
				int bw = (w - 6) / 2;
				addDrawableChild(button("Notes", x, py + 126, bw, 20, () -> go(Page.NOTES)));
				addDrawableChild(button("Messages", x + bw + 6, py + 126, bw, 20, () -> go(Page.MESSAGES)));
				addDrawableChild(button("Pay", x, py + 152, bw, 20, () -> go(Page.PAY)));
				addDrawableChild(button("Refresh", x + bw + 6, py + 152, bw, 20, () -> send("refresh", "", "")));
				addDrawableChild(button("Close", x, py + H - 26, w, 18, this::close));
			}
			case NOTES -> {
				for (int i = 0; i < NOTE_LINES; i++) {
					final int line = i;
					field(x, py + 34 + i * 22, w, noteLines[i], 120, "Note " + (i + 1),
							s -> noteLines[line] = s);
				}
				addDrawableChild(button("Save", x, py + 34 + NOTE_LINES * 22 + 4, w, 18, this::saveNotes));
				addDrawableChild(button("Home", x, py + H - 26, w, 18, () -> go(Page.HOME)));
			}
			case MESSAGES -> {
				field(x, py + 112, w, toText, 16, "To (player name)", s -> toText = s);
				field(x, py + 132, w, messageText, 120, "Message", s -> messageText = s);
				addDrawableChild(button("Send", x, py + 154, w, 18, () -> {
					send("msg", toText, messageText);
					messageText = "";
					rebuild();
				}));
				addDrawableChild(button("Home", x, py + H - 26, w, 18, () -> go(Page.HOME)));
			}
			case PAY -> {
				field(x, py + 66, w, toText, 16, "To (player name)", s -> toText = s);
				TextFieldWidget amount = field(x, py + 88, w, amountText, 7, "Amount", s -> amountText = s);
				amount.setTextPredicate(s -> s.matches("\\d{0,7}"));
				addDrawableChild(button("Send money", x, py + 110, w, 18, () -> {
					send("pay", toText, amountText);
					amountText = "";
					rebuild();
				}));
				addDrawableChild(button("Home", x, py + H - 26, w, 18, () -> go(Page.HOME)));
			}
		}
	}

	private ButtonWidget button(String label, int x, int y, int w, int h, Runnable action) {
		return ButtonWidget.builder(Text.literal(label), b -> action.run())
				.dimensions(x, y, w, h)
				.build();
	}

	private TextFieldWidget field(int x, int y, int w, String initial, int maxLength, String hint,
								  Consumer<String> onChange) {
		TextFieldWidget f = new TextFieldWidget(this.textRenderer, x, y, w, 16, Text.literal(hint));
		f.setMaxLength(maxLength);
		f.setText(initial);
		f.setPlaceholder(Text.literal(hint));
		f.setChangedListener(onChange);
		return addDrawableChild(f);
	}

	// ------------------------------------------------------------ actions

	private void go(Page next) {
		if (page == Page.NOTES) saveNotes();
		page = next;
		rebuild();
	}

	private void saveNotes() {
		send("note", String.join("\n", noteLines), "");
	}

	private void send(String action, String a, String b) {
		ClientPlayNetworking.send(new PhoneRequest(action, a, b));
	}

	@Override
	public void close() {
		if (page == Page.NOTES) saveNotes();
		super.close();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	// ------------------------------------------------------------ drawing

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		super.renderBackground(context, mouseX, mouseY, delta);
		// Phone body
		context.fill(px - 5, py - 5, px + W + 5, py + H + 5, 0xFF0B0B0F);
		context.fill(px - 3, py - 3, px + W + 3, py + H + 3, 0xFF3A3F4B);
		context.fill(px, py, px + W, py + H, 0xFF1B2433);
		// Status bar
		context.fill(px, py, px + W, py + 14, 0xFF0F1622);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		int x = px + 8;
		int w = W - 16;
		String clock = LocalTime.now().format(CLOCK);

		text(context, "SMP", px + 6, py + 3, 0xFF8FA3BF);
		text(context, clock, px + W - 6 - textRenderer.getWidth(clock), py + 3, 0xFFFFFFFF);

		switch (page) {
			case HOME -> {
				text(context, "Hi, " + data.me(), x, py + 24, 0xFFFFFFFF);
				text(context, clock, x, py + 40, 0xFFFFD966);
				text(context, LocalDate.now().toString(), x, py + 54, 0xFF8FA3BF);
				text(context, "Balance: $" + data.balance(), x, py + 74, 0xFF7DDC8B);
				MinecraftClient mc = MinecraftClient.getInstance();
				if (mc.player != null) {
					text(context, "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " "
							+ mc.player.getBlockZ(), x, py + 88, 0xFFFFFFFF);
				}
				text(context, "Players online: " + data.online().size(), x, py + 102, 0xFF8FA3BF);
			}
			case NOTES -> text(context, "Notes", x, py + 20, 0xFFFFD966);
			case MESSAGES -> {
				text(context, "Messages", x, py + 20, 0xFFFFD966);
				List<PhoneData.Message> all = data.messages();
				int shown = 7;
				int start = Math.max(0, all.size() - shown);
				int y = py + 34;
				if (all.isEmpty()) {
					text(context, "No messages yet", x, y, 0xFF8FA3BF);
				}
				for (int i = start; i < all.size(); i++) {
					PhoneData.Message m = all.get(i);
					boolean mine = m.from().equalsIgnoreCase(data.me());
					String line = mine ? "To " + m.to() + ": " + m.text() : m.from() + ": " + m.text();
					text(context, textRenderer.trimToWidth(line, w), x, y, mine ? 0xFF9CC8FF : 0xFF9BE3A0);
					y += 10;
				}
			}
			case PAY -> {
				text(context, "Pay", x, py + 20, 0xFFFFD966);
				text(context, "Balance: $" + data.balance(), x, py + 36, 0xFF7DDC8B);
				text(context, "Send money to a player", x, py + 50, 0xFF8FA3BF);
				String online = "Online: " + String.join(", ", data.online());
				text(context, textRenderer.trimToWidth(online, w), x, py + 136, 0xFF8FA3BF);
			}
		}

		if (!toast.isEmpty() && System.currentTimeMillis() < toastUntil) {
			text(context, textRenderer.trimToWidth(toast, w), x, py + H - 40, 0xFFFFB86B);
		}
	}

	private void text(DrawContext context, String s, int x, int y, int color) {
		context.drawText(this.textRenderer, s, x, y, color, false);
	}
}
