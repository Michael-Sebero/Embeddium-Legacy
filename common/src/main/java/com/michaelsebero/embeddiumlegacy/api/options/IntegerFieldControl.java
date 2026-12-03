package com.michaelsebero.embeddiumlegacy.api.options;

import org.embeddedt.embeddium.impl.gui.framework.DrawContext;
import org.embeddedt.embeddium.impl.gui.framework.InteractionContext;
import org.embeddedt.embeddium.impl.util.Dim2i;
import org.jetbrains.annotations.Nullable;
import org.taumc.celeritas.api.options.control.Control;
import org.taumc.celeritas.api.options.control.ControlElement;
import org.taumc.celeritas.api.options.control.ControlValueFormatter;
import org.taumc.celeritas.api.options.structure.Option;

/**
 * An integer option that is typed rather than dragged, for ranges a slider can't reasonably cover (Bobby Legacy's
 * render distance goes into the thousands).
 * <p>
 * Clicking the value starts editing; Enter, clicking anywhere else, or the screen being rebuilt ends it and stores the
 * value - clamped to the range - in the option. Like any other control's value it is then saved with Apply.
 * <p>
 * Only one field edits at a time. The options screen routes typed characters and edit keys here before the search
 * box ({@link #charTyped}, {@link #keyPressed}), and ends editing before handling any click ({@link #stopEditing}).
 */
public class IntegerFieldControl implements Control<Integer> {
    private static final int BOX_WIDTH = 60;
    private static final int MAX_DIGITS = 9;

    private static @Nullable Field editing;

    private final Option<Integer> option;
    private final int min, max;
    private final ControlValueFormatter formatter;

    public IntegerFieldControl(Option<Integer> option, int min, int max, ControlValueFormatter formatter) {
        if (max < min) {
            throw new IllegalArgumentException("The maximum value must not be less than the minimum value");
        }
        this.option = option;
        this.min = min;
        this.max = max;
        this.formatter = formatter;
    }

    @Override
    public ControlElement<Integer> createElement(Dim2i dim) {
        return new Field(this.option, dim, this.min, this.max, this.formatter);
    }

    @Override
    public Option<Integer> getOption() {
        return this.option;
    }

    @Override
    public int getMaxWidth() {
        return BOX_WIDTH + 70;
    }

    /** @return whether a field is being edited and took the character */
    public static boolean charTyped(int codePoint) {
        Field field = editing;
        return field != null && field.charTyped(codePoint);
    }

    /** @return whether a field is being edited and took the key */
    public static boolean keyPressed(InteractionContext.EditAction action) {
        Field field = editing;
        return field != null && field.keyPressed(action);
    }

    public static boolean isEditing() {
        return editing != null;
    }

    /** Ends editing, storing what was typed. Safe to call when nothing is being edited. */
    public static void stopEditing() {
        Field field = editing;
        editing = null;
        if (field != null) {
            field.commit();
        }
    }

    private static final class Field extends ControlElement<Integer> {
        private final Dim2i box;
        private final int min, max;
        private final ControlValueFormatter formatter;
        private String text = "";

        Field(Option<Integer> option, Dim2i dim, int min, int max, ControlValueFormatter formatter) {
            super(option, dim);
            this.min = min;
            this.max = max;
            this.formatter = formatter;
            this.box = new Dim2i(dim.getLimitX() - BOX_WIDTH - 6, dim.getCenterY() - 7, BOX_WIDTH, 14);
        }

        @Override
        public void render(DrawContext drawContext, int mouseX, int mouseY, float delta) {
            super.render(drawContext, mouseX, mouseY, delta);

            boolean isEditing = editing == this;
            boolean hovered = this.option.isAvailable() && this.box.containsCursor(mouseX, mouseY);
            drawContext.fill(this.box.x(), this.box.y(), this.box.getLimitX(), this.box.getLimitY(), 0xA0000000);
            drawContext.drawBorder(this.box.x(), this.box.y(), this.box.getLimitX(), this.box.getLimitY(),
                    isEditing ? 0xFFFFFFFF : hovered ? 0xFFA0A0A0 : 0xFF606060);

            int textY = this.box.getCenterY() - 4;
            if (isEditing) {
                drawContext.drawString(this.text + "_", this.box.x() + 4, textY, 0xFFFFFFFF);
            } else {
                String value = drawContext.extractString(this.formatter.format(this.option.getValue()));
                drawContext.drawString(value, this.box.getLimitX() - 4 - drawContext.getStringWidth(value), textY,
                        this.option.isAvailable() ? 0xFFFFFFFF : 0xFF808080);
            }
        }

        @Override
        public boolean mouseClicked(InteractionContext context, double mouseX, double mouseY, int button) {
            if (button != 0 || !this.option.isAvailable() || !this.dim.containsCursor(mouseX, mouseY)) {
                return false;
            }
            if (editing != this) {
                stopEditing();
                this.text = String.valueOf(this.option.getValue());
                editing = this;
                context.playClickSound();
            }
            return true;
        }

        boolean charTyped(int codePoint) {
            if (codePoint == '\r' || codePoint == '\n') {
                stopEditing();
            } else if (codePoint >= '0' && codePoint <= '9' && this.text.length() < MAX_DIGITS) {
                this.text += (char) codePoint;
            }
            return true;
        }

        boolean keyPressed(InteractionContext.EditAction action) {
            if (action == InteractionContext.EditAction.BACKSPACE && !this.text.isEmpty()) {
                this.text = this.text.substring(0, this.text.length() - 1);
            } else if (action == InteractionContext.EditAction.SELECT_ALL || action == InteractionContext.EditAction.CUT) {
                this.text = "";
            }
            return true;
        }

        void commit() {
            if (this.text.isEmpty()) {
                return;
            }
            int value = Math.max(this.min, Math.min(this.max, Integer.parseInt(this.text)));
            if (!this.option.getValue().equals(value)) {
                this.option.setValue(value);
            }
        }
    }
}
