import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class test_collision {
    public static void main(String[] args) {
        try {
            // Проверяем загрузку файлов
            File baseFile = new File("assets/sprites/MainHall.png");
            File overlayFile = new File("assets/sprites/MainHallCollision.png");

            System.out.println("MainHall.png существует: " + baseFile.exists());
            System.out.println("MainHallCollision.png существует: " + overlayFile.exists());

            if (baseFile.exists() && overlayFile.exists()) {
                BufferedImage baseMap = ImageIO.read(baseFile);
                BufferedImage overlay = ImageIO.read(overlayFile);

                System.out.println("MainHall размер: " + baseMap.getWidth() + "x" + baseMap.getHeight());
                System.out.println("MainHallCollision размер: " + overlay.getWidth() + "x" + overlay.getHeight());

                if (baseMap.getWidth() == overlay.getWidth() && baseMap.getHeight() == overlay.getHeight()) {
                    System.out.println("✓ Размеры совпадают!");

                    // Проверяем цвета
                    int solidPixelCount = 0;
                    for (int y = 0; y < Math.min(100, overlay.getHeight()); y++) {
                        for (int x = 0; x < Math.min(100, overlay.getWidth()); x++) {
                            int baseRgb = baseMap.getRGB(x, y);
                            int overlayRgb = overlay.getRGB(x, y);

                            int baseRed = (baseRgb >> 16) & 0xFF;
                            int baseGreen = (baseRgb >> 8) & 0xFF;
                            int baseBlue = baseRgb & 0xFF;
                            int overlayRed = (overlayRgb >> 16) & 0xFF;
                            int overlayGreen = (overlayRgb >> 8) & 0xFF;
                            int overlayBlue = overlayRgb & 0xFF;

                            int deltaRed = overlayRed - baseRed;
                            int deltaGreen = overlayGreen - baseGreen;
                            int deltaBlue = overlayBlue - baseBlue;

                            if (deltaRed >= 35 && deltaGreen >= 25 && deltaBlue <= 40) {
                                solidPixelCount++;
                            }
                        }
                    }
                    System.out.println("Найдено пикселей коллизии (в 100x100 квадрате): " + solidPixelCount);
                } else {
                    System.out.println("✗ Размеры не совпадают!");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

