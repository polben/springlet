package com.basics.webrtc_server.video;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalTime;

import org.springframework.stereotype.Component;

@Component
public class SyntheticVideoGenerator {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 480;

    private double angle = 0;

    public synchronized BufferedImage generateFrame() {

        BufferedImage image = new BufferedImage(
                WIDTH,
                HEIGHT,
                BufferedImage.TYPE_4BYTE_ABGR
        );

        Graphics2D g = image.createGraphics();

        g.setColor(new Color(16, 24, 32));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(Color.GREEN);
        g.setFont(new Font("Monospaced", Font.BOLD, 28));
        g.drawString("JAVA SYNTHETIC VIDEO", 100, 70);

        int x = (int) (320 + Math.sin(angle) * 150);
        int y = (int) (240 + Math.cos(angle * 2) * 100);

        g.setColor(Color.RED);
        g.fillOval(x - 35, y - 35, 70, 70);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.PLAIN, 18));
        g.drawString(LocalTime.now().toString(), 180, 420);

        g.setColor(Color.CYAN);
        g.drawRect(20, 20, WIDTH - 40, HEIGHT - 40);

        g.dispose();

        angle += 0.05;

        return image;
    }
}