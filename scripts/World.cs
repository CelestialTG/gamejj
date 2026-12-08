using Godot;
using System;

public partial class World : Node2D
{
    private const int WorldHalfSize = 4096;
    private static readonly Color GrassA = new("#567d48");
    private static readonly Color GrassB = new("#5b834b");
    private static readonly Color PathColor = new("#b99a64");
    private static readonly Color PathEdge = new("#806743");
    private Label _status = null!;
    private PlayerController _player = null!;

    public override void _Ready()
    {
        _player = GetNode<PlayerController>("Player");
        BuildHud();
        QueueRedraw();
    }

    public override void _Process(double delta)
    {
        bool running = Input.IsKeyPressed(Key.Shift);
        _status.Text = $"{(running ? "RUN" : "WALK")}  ·  {Mathf.RoundToInt(_player.GlobalPosition.X)}, {Mathf.RoundToInt(_player.GlobalPosition.Y)}";
    }

    public override void _Draw()
    {
        DrawRect(new Rect2(-WorldHalfSize, -WorldHalfSize, WorldHalfSize * 2, WorldHalfSize * 2), GrassA);

        // Subtle checkerboard grass tiles give the ground a handmade pixel-game feel.
        const int tile = 96;
        for (int y = -WorldHalfSize; y < WorldHalfSize; y += tile)
        for (int x = -WorldHalfSize; x < WorldHalfSize; x += tile)
        {
            int hash = (x / tile * 17 + y / tile * 31) & 7;
            if (hash == 0 || hash == 3)
                DrawRect(new Rect2(x, y, tile, tile), GrassB);
            if (hash == 2)
            {
                DrawRect(new Rect2(x + 18, y + 21, 3, 3), new Color("#719457"));
                DrawRect(new Rect2(x + 24, y + 25, 2, 2), new Color("#719457"));
            }
        }

        DrawPath();
        DrawScenery();
    }

    private void DrawPath()
    {
        // A winding path that stays near the starting area, then trails off into the world.
        Vector2[] points =
        {
            new(-1100, 460), new(-650, 250), new(-260, 310), new(100, 175),
            new(470, 255), new(780, 40), new(1120, -80), new(1450, -390),
            new(1880, -510), new(2300, -820)
        };
        for (int i = 0; i < points.Length - 1; i++)
        {
            DrawThickSegment(points[i], points[i + 1], 104, PathEdge);
            DrawThickSegment(points[i], points[i + 1], 88, PathColor);
        }
        foreach (Vector2 point in points)
        {
            DrawCircle(point, 52, PathEdge);
            DrawCircle(point, 44, PathColor);
        }
    }

    private void DrawThickSegment(Vector2 from, Vector2 to, float width, Color color)
    {
        Vector2 side = (to - from).Normalized().Orthogonal() * width * 0.5f;
        DrawColoredPolygon(new[] { from + side, to + side, to - side, from - side }, color);
    }

    private void DrawScenery()
    {
        // Deterministic decoration; clear of the spawn point and the central trail.
        var random = new Random(2026);
        for (int i = 0; i < 125; i++)
        {
            float x = random.Next(-WorldHalfSize + 100, WorldHalfSize - 100);
            float y = random.Next(-WorldHalfSize + 100, WorldHalfSize - 100);
            if (Mathf.Abs(x) < 400 && Mathf.Abs(y) < 350) continue;
            if (Mathf.Abs(y - (180 - x * 0.22f)) < 130) continue;

            if (i % 5 == 0)
                DrawRock(new Vector2(x, y), random.Next(12, 21));
            else if (i % 4 == 0)
                DrawFlowerPatch(new Vector2(x, y), random);
            else
                DrawTree(new Vector2(x, y), random.Next(18, 29));
        }
    }

    private void DrawTree(Vector2 p, int size)
    {
        DrawRect(new Rect2(p.X - 4, p.Y + size * 0.35f, 10, size * 0.65f), new Color("#554735"));
        DrawRect(new Rect2(p.X - size * 0.48f + 4, p.Y - size * 0.30f + 8, size, size * 0.72f), new Color("#35553a"));
        DrawRect(new Rect2(p.X - size * 0.50f, p.Y - size * 0.38f, size, size * 0.65f), new Color("#376c43"));
        DrawRect(new Rect2(p.X - size * 0.23f, p.Y - size * 0.53f, size * 0.52f, size * 0.31f), new Color("#467e4a"));
        DrawRect(new Rect2(p.X - size * 0.30f, p.Y - size * 0.25f, 5, 5), new Color("#589254"));
    }

    private void DrawRock(Vector2 p, int size)
    {
        DrawRect(new Rect2(p.X - size / 2f + 3, p.Y - size / 2f + 5, size, size * 0.72f), new Color("#666b61"));
        DrawRect(new Rect2(p.X - size / 2f, p.Y - size / 2f, size, size * 0.72f), new Color("#92988b"));
        DrawRect(new Rect2(p.X - size / 3f, p.Y - size / 2f + 2, size / 3f, 3), new Color("#b7b9a4"));
    }

    private void DrawFlowerPatch(Vector2 p, Random random)
    {
        Color[] colors = { new("#f3d87a"), new("#e89ab2"), new("#f1eee0") };
        for (int i = 0; i < 5; i++)
        {
            float x = p.X + random.Next(-14, 15);
            float y = p.Y + random.Next(-10, 11);
            DrawRect(new Rect2(x, y, 4, 4), colors[random.Next(colors.Length)]);
            DrawRect(new Rect2(x + 1, y + 4, 2, 3), new Color("#417143"));
        }
    }

    private void BuildHud()
    {
        var layer = new CanvasLayer { Name = "HUD" };
        AddChild(layer);
        var panel = new PanelContainer
        {
            Position = new Vector2(16, 16),
            CustomMinimumSize = new Vector2(330, 106),
            MouseFilter = Control.MouseFilterEnum.Ignore
        };
        panel.AddThemeStyleboxOverride("panel", new StyleBoxFlat
        {
            BgColor = new Color(0.08f, 0.10f, 0.09f, 0.88f),
            CornerRadiusTopLeft = 8,
            CornerRadiusTopRight = 8,
            CornerRadiusBottomLeft = 8,
            CornerRadiusBottomRight = 8,
            ContentMarginLeft = 14,
            ContentMarginTop = 10,
            ContentMarginRight = 14,
            ContentMarginBottom = 10
        });
        var stack = new VBoxContainer();
        stack.AddThemeConstantOverride("separation", 4);
        panel.AddChild(stack);
        var title = new Label { Text = "PIXEL WANDERER", MouseFilter = Control.MouseFilterEnum.Ignore };
        title.AddThemeColorOverride("font_color", new Color("#f4e5b8"));
        title.AddThemeFontSizeOverride("font_size", 18);
        stack.AddChild(title);
        var controls = new Label
        {
            Text = "WASD / стрелки — ходьба     Shift — бег\nКолесо мыши / + и − — масштаб     0 — сброс",
            MouseFilter = Control.MouseFilterEnum.Ignore
        };
        controls.AddThemeColorOverride("font_color", new Color("#d5dfcf"));
        controls.AddThemeFontSizeOverride("font_size", 13);
        stack.AddChild(controls);
        _status = new Label { Text = "WALK  ·  0, 0", MouseFilter = Control.MouseFilterEnum.Ignore };
        _status.AddThemeColorOverride("font_color", new Color("#a9d98a"));
        _status.AddThemeFontSizeOverride("font_size", 12);
        stack.AddChild(_status);
        layer.AddChild(panel);
    }
}
