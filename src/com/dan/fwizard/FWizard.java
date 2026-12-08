package com.dan.fwizard;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fstyle.FAnimationConfig;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.event.EventListenerList;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.EventListener;
import java.util.List;

/**
 * Mehrschrittiger Workflow im F-Style: Kopfzeile mit Schritt-Indikator
 * (Punkte oder nummerierte Kreise, animierter Fortschrittsbalken), Inhalt mit
 * Slide-Transition zwischen Schritten, Button-Leiste ("Zurück"/"Weiter"/"Fertig")
 * mit Pro-Schritt-Validierung.
 * <p>
 * Rendert ausschließlich aus einem {@link FWizardModel}. Navigation kann sowohl
 * über die eigenen Buttons/Indikator-Klicks als auch programmatisch am Model
 * erfolgen ({@code model.next()}, {@code goTo(...)}) — die Komponente reagiert
 * in beiden Fällen identisch, da sie über {@link PropertyChangeListener} an das
 * Model gebunden ist.
 */
public class FWizard extends JComponent {

    @FunctionalInterface
    public interface FWizardListener extends EventListener {
        void wizardFinished();
    }

    @FunctionalInterface
    public interface FWizardStepListener extends EventListener {
        void stepChanged(int oldIndex, int newIndex);
    }

    private FWizardModel model;
    private final PropertyChangeListener modelListener = this::onModelEvent;

    private FWizardIndicatorStyle indicatorStyle = FWizardIndicatorStyle.DOTS;
    private boolean animated = true;
    private boolean showStepTitles = true;

    private final EventListenerList listeners = new EventListenerList();

    private final IndicatorPanel indicatorPanel = new IndicatorPanel();
    private final ContentHost contentHost = new ContentHost();
    private final JPanel buttonBar = new JPanel(new BorderLayout());
    private final FButton backButton = new FButton("Zurück");
    private final FButton nextButton = new FButton("Weiter");
    private final JLabel errorLabel = new JLabel(" ");

    private int lastIndex = 0;
    private float progressDisplay = 0f;
    private float errorFlash = 0f;

    private Timer timer;
    private FTheme.ThemeListener themeListener;

    public FWizard() {
        setLayout(new BorderLayout(0, 0));
        setOpaque(false);

        indicatorPanel.setOpaque(false);
        contentHost.setOpaque(false);
        buttonBar.setOpaque(false);

        backButton.setVariant(FButtonVariant.GHOST);
        nextButton.setVariant(FButtonVariant.PRIMARY);
        backButton.addActionListener(e -> {
            if (model instanceof DefaultFWizardModel) {
                ((DefaultFWizardModel) model).previous();
            }
        });
        nextButton.addActionListener(e -> onNextClicked());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(backButton);
        buttons.add(nextButton);

        errorLabel.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        JPanel errorWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        errorWrap.setOpaque(false);
        errorWrap.add(errorLabel);

        buttonBar.add(errorWrap, BorderLayout.CENTER);
        buttonBar.add(buttons, BorderLayout.EAST);
        buttonBar.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 4, 4, 4));

        add(indicatorPanel, BorderLayout.NORTH);
        add(contentHost, BorderLayout.CENTER);
        add(buttonBar, BorderLayout.SOUTH);

        setModel(new DefaultFWizardModel());
        installTimer();
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FWizardModel getModel() {
        return model;
    }

    public void setModel(FWizardModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (this.model != null) {
            this.model.addPropertyChangeListener(modelListener);
        }
        lastIndex = model == null ? 0 : model.getCurrentIndex();
        progressDisplay = computeTargetProgress();
        rebuildContent(false);
        updateButtons();
        clearError();
        indicatorPanel.repaint();
    }

    private void onModelEvent(PropertyChangeEvent evt) {
        String name = evt.getPropertyName();
        if ("steps".equals(name)) {
            lastIndex = model.getCurrentIndex();
            rebuildContent(false);
            updateButtons();
            indicatorPanel.revalidate();
            indicatorPanel.repaint();
        } else if ("currentIndex".equals(name)) {
            int newIndex = model.getCurrentIndex();
            int oldIndex = lastIndex;
            if (newIndex != oldIndex) {
                int direction = newIndex > oldIndex ? 1 : -1;
                contentHost.beginTransition(direction, animated);
                lastIndex = newIndex;
                fireStepChanged(oldIndex, newIndex);
            }
            updateButtons();
            clearError();
            ensureRunning();
        }
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public FWizardIndicatorStyle getIndicatorStyle() {
        return indicatorStyle;
    }

    public void setIndicatorStyle(FWizardIndicatorStyle indicatorStyle) {
        this.indicatorStyle = indicatorStyle == null ? FWizardIndicatorStyle.DOTS : indicatorStyle;
        indicatorPanel.repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
    }

    public boolean isShowStepTitles() {
        return showStepTitles;
    }

    public void setShowStepTitles(boolean showStepTitles) {
        this.showStepTitles = showStepTitles;
        indicatorPanel.revalidate();
        indicatorPanel.repaint();
    }

    public void addWizardListener(FWizardListener l) {
        listeners.add(FWizardListener.class, l);
    }

    public void removeWizardListener(FWizardListener l) {
        listeners.remove(FWizardListener.class, l);
    }

    public void addWizardStepListener(FWizardStepListener l) {
        listeners.add(FWizardStepListener.class, l);
    }

    public void removeWizardStepListener(FWizardStepListener l) {
        listeners.remove(FWizardStepListener.class, l);
    }

    private void fireWizardFinished() {
        for (FWizardListener l : listeners.getListeners(FWizardListener.class)) {
            l.wizardFinished();
        }
    }

    private void fireStepChanged(int oldIndex, int newIndex) {
        for (FWizardStepListener l : listeners.getListeners(FWizardStepListener.class)) {
            l.stepChanged(oldIndex, newIndex);
        }
    }

    // ------------------------------------------------------------------
    // Theme-Bindung
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        themeListener = theme -> {
            errorLabel.setFont(theme.getFont(FFontRole.CAPTION));
            revalidate();
            repaint();
        };
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
        super.removeNotify();
    }

    // ------------------------------------------------------------------
    // Interaktion
    // ------------------------------------------------------------------

    private void onNextClicked() {
        if (model == null) {
            return;
        }
        if (isLastStep()) {
            String err = model.getSteps().isEmpty() ? null
                    : model.getSteps().get(model.getCurrentIndex()).validate();
            if (err != null) {
                showError(err);
                return;
            }
            fireWizardFinished();
            return;
        }
        boolean advanced = (model instanceof DefaultFWizardModel) && ((DefaultFWizardModel) model).next();
        if (!advanced) {
            String err = model.getSteps().isEmpty() ? "Kein Schritt vorhanden"
                    : model.getSteps().get(model.getCurrentIndex()).validate();
            showError(err != null ? err : "Weiter nicht möglich");
        }
    }

    private boolean isLastStep() {
        return model != null && !model.getSteps().isEmpty()
                && model.getCurrentIndex() == model.getSteps().size() - 1;
    }

    private void showError(String message) {
        errorLabel.setText(message == null ? " " : message);
        errorLabel.revalidate();
        buttonBar.revalidate();
        errorFlash = 1f;
        ensureRunning();
    }

    private void clearError() {
        errorLabel.setText(" ");
        errorLabel.revalidate();
        buttonBar.revalidate();
        errorFlash = 0f;
    }

    private void updateButtons() {
        boolean hasModel = model != null && !model.getSteps().isEmpty();
        backButton.setEnabled(hasModel && model.getCurrentIndex() > 0);
        nextButton.setText(isLastStep() ? "Fertig" : "Weiter");
        nextButton.setVariant(isLastStep() ? FButtonVariant.SUCCESS : FButtonVariant.PRIMARY);
    }

    private void rebuildContent(boolean animate) {
        contentHost.resetToCurrent();
    }

    private float computeTargetProgress() {
        if (model == null || model.getSteps().size() < 2) {
            return 0f;
        }
        return model.getCurrentIndex() / (float) (model.getSteps().size() - 1);
    }

    // ------------------------------------------------------------------
    // Animation (ein 16ms-Timer für Fortschrittsbalken, Slide-Transition, Error-Flash)
    // ------------------------------------------------------------------

    private void installTimer() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        timer = new Timer(cfg.timerIntervalMs, e -> tick());
        timer.setRepeats(true);
    }

    private void tick() {
        FAnimationConfig cfg = FTheme.getInstance().getAnimationConfig();
        boolean anyRunning = false;

        float targetProgress = computeTargetProgress();
        if (animated) {
            float next = (float) (progressDisplay + (targetProgress - progressDisplay) * cfg.hoverEaseIn);
            if (Math.abs(targetProgress - next) < cfg.settleThreshold) {
                next = targetProgress;
            } else {
                anyRunning = true;
            }
            progressDisplay = next;
        } else {
            progressDisplay = targetProgress;
        }

        if (contentHost.tickTransition(cfg)) {
            anyRunning = true;
        }

        if (errorFlash > 0f) {
            errorFlash *= 0.85f;
            if (errorFlash < 0.02f) {
                errorFlash = 0f;
            } else {
                anyRunning = true;
            }
        }

        indicatorPanel.repaint();
        errorLabel.setForeground(blendErrorColor());

        if (!anyRunning) {
            timer.stop();
        }
    }

    private Color blendErrorColor() {
        FTheme theme = FTheme.getInstance();
        return FColors.blend(theme.getTextMuted(), theme.getAccent(), errorFlash);
    }

    private void ensureRunning() {
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    // ------------------------------------------------------------------
    // Indikator-Kopfzeile
    // ------------------------------------------------------------------

    private final class IndicatorPanel extends JComponent {

        private final List<java.awt.Rectangle> dotHit = new ArrayList<>();

        IndicatorPanel() {
            setFocusable(false);
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    updateCursor(e.getPoint());
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    handleClick(e.getPoint());
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private void updateCursor(Point p) {
            int idx = hitTest(p);
            boolean reachable = idx >= 0 && model instanceof DefaultFWizardModel
                    && idx <= ((DefaultFWizardModel) model).getHighestReached() && idx != model.getCurrentIndex();
            setCursor(Cursor.getPredefinedCursor(reachable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        }

        private void handleClick(Point p) {
            int idx = hitTest(p);
            if (idx >= 0 && model instanceof DefaultFWizardModel) {
                ((DefaultFWizardModel) model).goTo(idx);
            }
        }

        private int hitTest(Point p) {
            for (int i = 0; i < dotHit.size(); i++) {
                if (dotHit.get(i).contains(p)) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) {
                return super.getPreferredSize();
            }
            int h = showStepTitles ? 56 : 34;
            return new Dimension(200, h);
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (model == null || model.getSteps().isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                FTheme theme = FTheme.getInstance();
                List<FWizardStep> steps = model.getSteps();
                int n = steps.size();
                int w = getWidth();
                int dotY = 16;
                int dotR = 8;
                int margin = 28;
                float usable = Math.max(1, w - 2 * margin);

                dotHit.clear();
                int[] centers = new int[n];
                for (int i = 0; i < n; i++) {
                    centers[i] = n == 1 ? w / 2 : Math.round(margin + usable * i / (n - 1));
                }

                // Basislinie (gedämpft)
                g2.setColor(FColors.withAlpha(theme.getTextMuted(), 90));
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(centers[0], dotY, centers[n - 1], dotY);

                // Fortschrittslinie (Primärfarbe, animiert bis progressDisplay)
                float progressX = centers[0] + (centers[n - 1] - centers[0]) * progressDisplay;
                g2.setColor(theme.getPrimary());
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(centers[0], dotY, Math.round(progressX), dotY);

                Font font = theme.getFont(FFontRole.CAPTION);
                g2.setFont(font);
                FontMetrics fm = g2.getFontMetrics();

                int highestReached = model instanceof DefaultFWizardModel
                        ? ((DefaultFWizardModel) model).getHighestReached() : model.getCurrentIndex();

                for (int i = 0; i < n; i++) {
                    int cx = centers[i];
                    boolean isCurrent = i == model.getCurrentIndex();
                    boolean isVisited = i <= model.getCurrentIndex();
                    boolean isReachable = i <= highestReached;

                    int r = isCurrent ? dotR + 2 : dotR;
                    dotHit.add(new java.awt.Rectangle(cx - r - 3, dotY - r - 3, 2 * r + 6, 2 * r + 6));

                    if (isVisited) {
                        g2.setColor(theme.getPrimary());
                        g2.fillOval(cx - r, dotY - r, 2 * r, 2 * r);
                        if (isCurrent) {
                            g2.setColor(FColors.withAlpha(theme.getPrimary(), 90));
                            g2.setStroke(new BasicStroke(2f));
                            g2.drawOval(cx - r - 4, dotY - r - 4, 2 * r + 8, 2 * r + 8);
                        }
                    } else {
                        g2.setColor(theme.getBackground());
                        g2.fillOval(cx - r, dotY - r, 2 * r, 2 * r);
                        g2.setColor(FColors.withAlpha(theme.getTextMuted(), isReachable ? 200 : 120));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawOval(cx - r, dotY - r, 2 * r, 2 * r);
                    }

                    if (indicatorStyle == FWizardIndicatorStyle.NUMBERED) {
                        String num = String.valueOf(i + 1);
                        int tw = fm.stringWidth(num);
                        g2.setColor(isVisited ? theme.getBackground() : theme.getTextMuted());
                        g2.drawString(num, cx - tw / 2, dotY + (fm.getAscent() - fm.getDescent()) / 2);
                    }

                    if (showStepTitles) {
                        String title = steps.get(i).getTitle();
                        int tw = fm.stringWidth(title);
                        g2.setColor(isCurrent ? theme.getText() : FColors.withAlpha(theme.getTextMuted(), 200));
                        g2.drawString(title, Math.max(0, cx - tw / 2), dotY + dotR + fm.getAscent() + 6);
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }

    // ------------------------------------------------------------------
    // Content-Host mit Slide-Transition
    // ------------------------------------------------------------------

    private final class ContentHost extends JPanel {

        private JComponent current;
        private JComponent outgoing;
        private JComponent incoming;
        private int direction;
        private float slideProgress = 1f;
        private boolean transitioning = false;

        ContentHost() {
            setLayout(null);
        }

        void resetToCurrent() {
            removeAll();
            transitioning = false;
            current = (model != null && !model.getSteps().isEmpty())
                    ? model.getSteps().get(model.getCurrentIndex()).getContent() : null;
            if (current != null) {
                add(current);
            }
            layoutStatic();
            revalidate();
            repaint();
        }

        void beginTransition(int dir, boolean animate) {
            if (model == null || model.getSteps().isEmpty()) {
                return;
            }
            JComponent target = model.getSteps().get(model.getCurrentIndex()).getContent();
            if (target == current) {
                return;
            }
            if (!animate || getWidth() <= 0) {
                removeAll();
                current = target;
                add(current);
                layoutStatic();
                revalidate();
                repaint();
                return;
            }
            if (transitioning && outgoing != null) {
                remove(outgoing);
            }
            outgoing = current;
            incoming = target;
            direction = dir;
            slideProgress = 0f;
            transitioning = true;
            current = target;
            add(incoming);
            layoutTransition();
            revalidate();
            repaint();
        }

        /** Wird vom FWizard-Timer aufgerufen. Liefert {@code true}, solange die Transition läuft. */
        boolean tickTransition(FAnimationConfig cfg) {
            if (!transitioning) {
                return false;
            }
            float next = (float) (slideProgress + (1f - slideProgress) * cfg.hoverEaseIn);
            if (1f - next < cfg.settleThreshold) {
                next = 1f;
            }
            slideProgress = next;
            layoutTransition();
            repaint();
            if (slideProgress >= 1f) {
                if (outgoing != null) {
                    remove(outgoing);
                }
                outgoing = null;
                incoming = null;
                transitioning = false;
                layoutStatic();
                revalidate();
                return false;
            }
            return true;
        }

        private void layoutStatic() {
            int w = getWidth();
            int h = getHeight();
            if (current != null) {
                current.setBounds(0, 0, w, h);
            }
        }

        private void layoutTransition() {
            int w = getWidth();
            int h = getHeight();
            if (outgoing != null) {
                int x = Math.round(-direction * w * slideProgress);
                outgoing.setBounds(x, 0, w, h);
            }
            if (incoming != null) {
                int x = Math.round(direction * w * (1f - slideProgress));
                incoming.setBounds(x, 0, w, h);
            }
        }

        @Override
        public void doLayout() {
            if (transitioning) {
                layoutTransition();
            } else {
                layoutStatic();
            }
        }

        @Override
        public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) {
                return super.getPreferredSize();
            }
            JComponent ref = incoming != null ? incoming : current;
            if (ref != null) {
                Dimension d = ref.getPreferredSize();
                return new Dimension(Math.max(d.width, 200), Math.max(d.height, 120));
            }
            return new Dimension(200, 120);
        }
    }
}
