package ee.taltech.examplegame.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

public class Font {
    private static final String EXTENDED_CHARACTERS = FreeTypeFontGenerator.DEFAULT_CHARS +
            "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ" +
            "абвгдеёжзийклмнопрстуфхцчшщъыьэюя" +
            "ÄÖÕÜäöõü" +
            "«»„“”’" +
            "–—…";
    private static final FreeTypeFontGenerator pixelFontGenerator = new FreeTypeFontGenerator(
            Gdx.files.internal("fonts/PixelifySans-VariableFont_wght.ttf"));
    private static final FreeTypeFontGenerator arialFontGenerator = new FreeTypeFontGenerator(
            Gdx.files.internal("fonts/arial.ttf"));
    private static final FreeTypeFontGenerator cinzelFontGenerator = new FreeTypeFontGenerator(
            Gdx.files.internal("fonts/Cinzel-Regular.ttf"));

    public static BitmapFont getPixelFont(int fontSize) {
        var parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = fontSize;
        parameter.characters = EXTENDED_CHARACTERS;

        return pixelFontGenerator.generateFont(parameter);
    }

    public static BitmapFont getArialFont(int fontSize) {
        var parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = fontSize;
        parameter.characters = EXTENDED_CHARACTERS;

        return arialFontGenerator.generateFont(parameter);
    }

    public static BitmapFont getCinzelFont(int fontSize) {
        var parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = fontSize;
        parameter.characters = EXTENDED_CHARACTERS;
        parameter.color = Color.WHITE;

        return cinzelFontGenerator.generateFont(parameter);
    }
}
