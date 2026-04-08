import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class test_collision2 {
    public static void main(String[] args) {
        try {
            BufferedImage baseMap = ImageIO.read(new File("assets/sprites/MainHall.png"));
            BufferedImage overlay = ImageIO.read(new File("assets/sprites/MainHallCollision.png"));

            System.out.println("Анализируем всю карту для коллизий...");

            int solidPixelCount = 0;
            int totalPixels = overlay.getWidth() * overlay.getHeight();

            for (int y = 0; y < overlay.getHeight(); y++) {
                for (int x = 0; x < overlay.getWidth(); x++) {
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
                    int colorScore = deltaRed + deltaGreen - Math.max(deltaBlue, 0);

                    if (deltaRed >= 35 && deltaGreen >= 25 && deltaBlue <= 40 && colorScore >= 95) {
                        solidPixelCount++;
                    }
                }
                if (y % 432 == 0) {
                    System.out.println("Прогресс: " + (y * 100 / overlay.getHeight()) + "%");
                }
            }

            System.out.println("\n=== РЕЗУЛЬТАТЫ ===");
            System.out.println("Всего пикселей: " + totalPixels);
            System.out.println("Пикселей коллизии: " + solidPixelCount);
            System.out.println("Процент покрытия: " + String.format("%.2f%%", (solidPixelCount * 100.0 / totalPixels)));

            if (solidPixelCount > 0) {
                System.out.println("\n✓ Коллизии успешно загружены!");
            } else {
                System.out.println("\n✗ Коллизии не найдены!");
                System.out.println("Проверьте, что MainHallCollision.png содержит жёлтые границы!");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

