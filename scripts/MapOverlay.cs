using Godot;

public partial class MapOverlay : Control
{
    private const float HalfWidth = 900.0f;
    private const float HalfHeight = 560.0f;
    private Vector2 _playerPosition;
    private bool _insideHouse;
    private bool _hasPlayerState;

    public override void _Ready()
    {
        MouseFilter = MouseFilterEnum.Stop;
        SetAnchorsAndOffsetsPreset(LayoutPreset.FullRect);
    }

    public void UpdatePlayer(Vector2 position, bool insideHouse)
    {
        if (_hasPlayerState && _playerPosition == position && _insideHouse == insideHouse) return;
        _hasPlayerState = true;
        _playerPosition = position;
        _insideHouse = insideHouse;
        QueueRedraw();
    }

    public override void _Draw()
    {
        Vector2 screen = Size;
        if (screen.X < 100 || screen.Y < 100) screen = GetViewportRect().Size;
        DrawRect(new Rect2(Vector2.Zero, screen), new Color(0.035f, 0.05f, 0.045f, 0.91f));

        float panelWidth = Mathf.Min(850, screen.X - 48);
        float panelHeight = Mathf.Min(470, screen.Y - 36);
        var panel = new Rect2((screen.X - panelWidth) * 0.5f, (screen.Y - panelHeight) * 0.5f, panelWidth, panelHeight);
        DrawRect(new Rect2(panel.Position + new Vector2(5, 7), panel.Size), new Color("#0b100d"));
        DrawRect(panel, new Color("#202a22"));
        DrawRect(new Rect2(panel.Position + new Vector2(2, 2), panel.Size - new Vector2(4, 4)), new Color("#29372b"));

        DrawString(ThemeDB.FallbackFont, panel.Position + new Vector2(22, 32), "КАРТА ДОЛИНЫ", HorizontalAlignment.Left, -1, 20, new Color("#f4e5b8"));
        DrawString(ThemeDB.FallbackFont, panel.Position + new Vector2(panel.Size.X - 205, 31), "G / ESC — закрыть", HorizontalAlignment.Left, -1, 13, new Color("#d0d9c7"));

        float availableWidth = panel.Size.X - 40;
        float availableHeight = panel.Size.Y - 112;
        float mapWidth = Mathf.Min(availableWidth, availableHeight * (HalfWidth / HalfHeight));
        float mapHeight = mapWidth * (HalfHeight / HalfWidth);
        var mapRect = new Rect2(
            panel.Position + new Vector2((panel.Size.X - mapWidth) * 0.5f, 50 + (availableHeight - mapHeight) * 0.5f),
            new Vector2(mapWidth, mapHeight));
        DrawRect(new Rect2(mapRect.Position - new Vector2(3, 3), mapRect.Size + new Vector2(6, 6)), new Color("#18231b"));
        DrawMap(mapRect);

        float footerY = panel.Position.Y + panel.Size.Y - 29;
        DrawString(ThemeDB.FallbackFont, new Vector2(panel.Position.X + 22, footerY), "Зелёный — лес   ·   серый — горы   ·   золотой — степь   ·   цветной — поляна", HorizontalAlignment.Left, -1, 12, new Color("#d5dfcf"));
        DrawCircle(MapPoint(_playerPosition, mapRect), 9, new Color("#542f2b"));
        DrawCircle(MapPoint(_playerPosition, mapRect), 6, new Color("#ffdf72"));
        DrawString(ThemeDB.FallbackFont, MapPoint(_playerPosition, mapRect) + new Vector2(10, -8), "ТЫ", HorizontalAlignment.Left, -1, 11, new Color("#fff1b4"));
        if (_insideHouse)
            DrawString(ThemeDB.FallbackFont, panel.Position + new Vector2(panel.Size.X - 160, footerY), "ВНУТРИ ДОМА", HorizontalAlignment.Left, -1, 12, new Color("#f1c887"));
    }

    private void DrawMap(Rect2 rect)
    {
        DrawRect(rect, new Color("#638a50"));
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(-900, -560), new Vector2(-360, -560), new Vector2(-405, -360),
            new Vector2(-470, -250), new Vector2(-430, -95), new Vector2(-510, 30),
            new Vector2(-475, 190), new Vector2(-560, 365), new Vector2(-530, 560), new Vector2(-900, 560)
        }, new Color("#537448"));
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(330, 560), new Vector2(380, 430), new Vector2(345, 305),
            new Vector2(450, 205), new Vector2(600, 190), new Vector2(690, 235),
            new Vector2(900, 205), new Vector2(900, 560)
        }, new Color("#a2a05c"));
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(-280, 560), new Vector2(-250, 390), new Vector2(-150, 315),
            new Vector2(10, 350), new Vector2(120, 300), new Vector2(300, 360), new Vector2(355, 560)
        }, new Color("#71915a"));
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(-900, -560), new Vector2(900, -560), new Vector2(900, -405),
            new Vector2(700, -370), new Vector2(480, -405), new Vector2(260, -365),
            new Vector2(20, -405), new Vector2(-230, -370), new Vector2(-480, -410),
            new Vector2(-700, -385), new Vector2(-900, -420)
        }, new Color("#818875"));

        // A clear mountain silhouette across the north of the mini-map.
        for (int i = 0; i < 8; i++)
        {
            float x = -760 + i * 205;
            Vector2 peak = new(x, -548);
            DrawWorldPolygon(rect, new[]
            {
                new Vector2(x - 84, -425), peak, new Vector2(x + 84, -425),
                new Vector2(x + 48, -405), new Vector2(x - 52, -405)
            }, new Color("#68746f"));
            DrawWorldPolygon(rect, new[]
            {
                peak, new Vector2(x - 20, -505), new Vector2(x + 7, -516), new Vector2(x + 28, -496),
                new Vector2(x + 11, -503), new Vector2(x, -493)
            }, new Color("#e5e5d4"));
        }

        // Pond
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(-825, -263), new Vector2(-802, -310), new Vector2(-748, -331),
            new Vector2(-685, -325), new Vector2(-619, -296), new Vector2(-597, -251),
            new Vector2(-627, -205), new Vector2(-687, -188), new Vector2(-755, -197), new Vector2(-810, -216)
        }, new Color("#b5a071"));
        DrawWorldPolygon(rect, new[]
        {
            new Vector2(-809, -262), new Vector2(-787, -298), new Vector2(-743, -316),
            new Vector2(-685, -312), new Vector2(-633, -289), new Vector2(-614, -251),
            new Vector2(-640, -216), new Vector2(-692, -202), new Vector2(-752, -209), new Vector2(-793, -225)
        }, new Color("#4d9290"));

        // Trail outlines and pale dirt surface.
        Vector2[][] roads =
        {
            new[] { new Vector2(-820, 120), new Vector2(-590, 90), new Vector2(-330, 45), new Vector2(-100, 5), new Vector2(140, 25), new Vector2(370, 80), new Vector2(620, 70), new Vector2(820, 160) },
            new[] { new Vector2(-330, 45), new Vector2(-350, -55), new Vector2(-420, -105), new Vector2(-430, -142) },
            new[] { new Vector2(370, 80), new Vector2(500, 10), new Vector2(475, -75), new Vector2(420, -103) },
            new[] { new Vector2(-330, 45), new Vector2(-300, 155), new Vector2(-350, 245), new Vector2(-390, 360) }
        };
        foreach (Vector2[] road in roads)
        {
            for (int i = 0; i < road.Length - 1; i++)
            {
                DrawLine(MapPoint(road[i], rect), MapPoint(road[i + 1], rect), new Color("#806746"), 12, false);
                DrawLine(MapPoint(road[i], rect), MapPoint(road[i + 1], rect), new Color("#c7a777"), 8, false);
                DrawLine(MapPoint(road[i], rect), MapPoint(road[i + 1], rect), new Color("#d1b487"), 4, false);
            }
        }

        DrawPondsideFlowers(rect);
        DrawHouseMarker(rect, new Vector2(-430, -205), new Color("#9d5143"));
        DrawHouseMarker(rect, new Vector2(420, -165), new Color("#55775f"));
        DrawHouseMarker(rect, new Vector2(-390, 300), new Color("#956c43"));
        DrawString(ThemeDB.FallbackFont, MapPoint(new Vector2(-710, -160), rect), "ПРУД", HorizontalAlignment.Left, -1, 10, new Color("#e4eee0"));
        DrawString(ThemeDB.FallbackFont, MapPoint(new Vector2(-680, 105), rect), "ЛЕС", HorizontalAlignment.Left, -1, 11, new Color("#e4eee0"));
        DrawString(ThemeDB.FallbackFont, MapPoint(new Vector2(95, 430), rect), "ЦВЕТЫ", HorizontalAlignment.Left, -1, 11, new Color("#fff0c4"));
        DrawString(ThemeDB.FallbackFont, MapPoint(new Vector2(620, 470), rect), "СТЕПЬ", HorizontalAlignment.Left, -1, 11, new Color("#fff0c4"));
        DrawString(ThemeDB.FallbackFont, MapPoint(new Vector2(160, -485), rect), "ГОРЫ", HorizontalAlignment.Left, -1, 11, new Color("#f4f1df"));
        DrawRect(rect, new Color(0, 0, 0, 0), false, 2);
    }

    private void DrawPondsideFlowers(Rect2 rect)
    {
        for (int i = 0; i < 32; i++)
        {
            float x = -260 + (i * 59 % 520);
            float y = 355 + (i * 31 % 155);
            Vector2 p = MapPoint(new Vector2(x, y), rect);
            DrawRect(new Rect2(p, new Vector2(3, 3)), i % 2 == 0 ? new Color("#edc276") : new Color("#e49eb0"));
        }
    }

    private void DrawHouseMarker(Rect2 rect, Vector2 world, Color roof)
    {
        Vector2 p = MapPoint(world, rect);
        DrawRect(new Rect2(p - new Vector2(7, 5), new Vector2(14, 10)), new Color("#f0dfb3"));
        DrawRect(new Rect2(p - new Vector2(8, 7), new Vector2(16, 4)), roof);
        DrawRect(new Rect2(p - new Vector2(2, 1), new Vector2(4, 6)), new Color("#74513a"));
    }

    private void DrawWorldPolygon(Rect2 rect, Vector2[] worldPoints, Color color)
    {
        var points = new Vector2[worldPoints.Length];
        for (int i = 0; i < worldPoints.Length; i++) points[i] = MapPoint(worldPoints[i], rect);
        DrawColoredPolygon(points, color);
    }

    private Vector2 MapPoint(Vector2 world, Rect2 rect)
    {
        return new Vector2(
            rect.Position.X + (world.X + HalfWidth) / (HalfWidth * 2) * rect.Size.X,
            rect.Position.Y + (world.Y + HalfHeight) / (HalfHeight * 2) * rect.Size.Y);
    }
}
