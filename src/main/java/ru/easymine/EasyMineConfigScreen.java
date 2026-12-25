package ru.easymine;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class EasyMineConfigScreen extends Screen {
    private final Screen parent;

    public EasyMineConfigScreen(Screen parent) {
        super(Text.translatable("screen.easymine.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 4;

        addDrawableChild(ButtonWidget.builder(enabledText(), button -> {
            EasyMineConfig.enabled = !EasyMineConfig.enabled;
            EasyMineConfig.save();
            button.setMessage(enabledText());
        }).dimensions(center - 115, top, 230, 20).build());

        addDrawableChild(ButtonWidget.builder(modeText(), button -> {
            EasyMineConfig.mode = EasyMineConfig.mode.next();
            EasyMineConfig.save();
            button.setMessage(modeText());
        }).dimensions(center - 115, top + 26, 230, 20).build());

        addDrawableChild(ButtonWidget.builder(widthText(), button -> {
            EasyMineConfig.width = EasyMineConfig.width >= 5 ? 1 : EasyMineConfig.width + 1;
            EasyMineConfig.save();
            button.setMessage(widthText());
        }).dimensions(center - 115, top + 52, 230, 20).build());

        addDrawableChild(ButtonWidget.builder(heightText(), button -> {
            EasyMineConfig.height = EasyMineConfig.height >= 5 ? 1 : EasyMineConfig.height + 1;
            EasyMineConfig.save();
            button.setMessage(heightText());
        }).dimensions(center - 115, top + 78, 230, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), button -> close())
                .dimensions(center - 115, top + 116, 230, 20)
                .build());
    }

    private Text enabledText() {
        return Text.translatable("screen.easymine.enabled", EasyMineConfig.enabled);
    }

    private Text modeText() {
        return Text.translatable(
                "screen.easymine.mode",
                Text.translatable("mode.easymine." + EasyMineConfig.mode.name().toLowerCase())
        );
    }

    private Text widthText() {
        return Text.translatable("screen.easymine.width", EasyMineConfig.width);
    }

    private Text heightText() {
        return Text.translatable("screen.easymine.height", EasyMineConfig.height);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 22, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }
}
