using Godot;
using System;
using System.Collections.Generic;

public partial class World : Node2D
{
    private const float HalfWidth = 900.0f;
    private const float HalfHeight = 560.0f;
    private static readonly Vector2 InteriorOrigin = new(2600, 0);

    private static readonly Color GrassA = new("#638a50");
    private static readonly Color GrassB = new("#6b9256");
    private static readonly Color GrassLight = new("#7b9c5f");
    private static readonly Color PathColor = new("#c7a777");
    private static readonly Color PathEdge = new("#987b55");

    private readonly List<Prop> _props = new();
    private readonly House[] _houses =
    {
        new(new Vector2(-430, -205), new Color("#e9d5a5"), new Color("#9d5143"), "Коттедж у ручья"),
        new(new Vector2(420, -165), new Color("#ddc993"), new Color("#55775f"), "Зелёный дом"),
        new(new Vector2(-390, 300), new Color("#e6c89a"), new Color("#956c43"), "Лесной домик")
    };

    private readonly Vector2[][] _roads =
    {
        new[] { new Vector2(-820, 120), new Vector2(-590, 90), new Vector2(-330, 45), new Vector2(-100, 5), new Vector2(140, 25), new Vector2(370, 80), new Vector2(620, 70), new Vector2(820, 160) },
        new[] { new Vector2(-330, 45), new Vector2(-350, -55), new Vector2(-420, -105), new Vector2(-430, -142) },
        new[] { new Vector2(370, 80), new Vector2(500, 10), new Vector2(475, -75), new Vector2(420, -103) },
        new[] { new Vector2(-330, 45), new Vector2(-300, 155), new Vector2(-350, 245), new Vector2(-390, 360) }
    };

    private PlayerController _player = null!;
    private CameraZoom _camera = null!;
    private Label _status = null!;
    private bool _insideHouse;
    private int _currentHouse;

    private enum PropKind { Tree, Bush, Flowers, Rock }

    private sealed class Prop
    {
        public Vector2 Position { get; }
        public int Size { get; }
        public int Variant { get; }
        public PropKind Kind { get; }

        public Prop(Vector2 position, int size, int variant, PropKind kind)
        {
            Position = position;
            Size = size;
            Variant = variant;
            Kind = kind;
        }
    }

    private sealed class House
    {
        public Vector2 Center { get; }
        public Color Wall { get; }
        public Color Roof { get; }
        public string Name { get; }

        public House(Vector2 center, Color wall, Color roof, string name)
        {
            Center = center;
            Wall = wall;
            Roof = roof;
            Name = name;
        }

        public Vector2 DoorPosition => Center + new Vector2(0, 60);
    }

    public override void _Ready()
    {
        _player = GetNode<PlayerController>("Player");
        _camera = _player.GetNode<CameraZoom>("Camera2D");
        GenerateMap();
        BuildCollisions();
        BuildInteriorCollisions();
        BuildHud();
        _camera.SetMapBounds(-HalfWidth, HalfWidth, -HalfHeight, HalfHeight);
        QueueRedraw();
    }

    public override void _Process(double delta)
    {
        if (_insideHouse)
        {
            _status.Text = $"{_houses[_currentHouse].Name}  ·  E у двери — выйти";
            return;
        }

        int nearbyHouse = GetNearbyHouse();
        _status.Text = nearbyHouse >= 0
            ? $"{_houses[nearbyHouse].Name}  ·  нажми E, чтобы войти"
            : "Тихая долина  ·  найди дом и нажми E у двери";
    }

    public override void _UnhandledInput(InputEvent @event)
    {
        if (@event is InputEventKey key && key.Pressed && !key.Echo && key.Keycode == Key.E)
            TryInteractWithHouse();
    }

    public override void _Draw()
    {
        if (_insideHouse)
        {
            DrawInterior();
            return;
        }

        DrawGround();
        DrawRoads();
        foreach (House house in _houses)
            DrawHouse(house);
        foreach (Prop prop in _props)
        {
            switch (prop.Kind)
            {
                case PropKind.Tree: DrawTree(prop); break;
                case PropKind.Bush: DrawBush(prop); break;
                case PropKind.Flowers: DrawFlowers(prop); break;
                case PropKind.Rock: DrawRock(prop); break;
            }
        }
        DrawMapEdge();
    }

    private void GenerateMap()
    {
        var random = new Random(20261208);
        for (int i = 0; i < 215; i++)
        {
            var position = new Vector2(random.Next(-830, 831), random.Next(-490, 491));
            if (position.Length() < 155 || IsNearHouse(position, 105) || IsNearRoad(position, 48))
                continue;

            PropKind kind = (i % 7) switch
            {
                0 => PropKind.Rock,
                1 or 2 => PropKind.Bush,
                3 => PropKind.Flowers,
                _ => PropKind.Tree
            };
            _props.Add(new Prop(position, random.Next(17, 29), random.Next(0, 3), kind));
        }
    }

    private void BuildCollisions()
    {
        AddObstacle(new Vector2(0, -HalfHeight - 30), new Vector2(HalfWidth * 2, 60));
        AddObstacle(new Vector2(0, HalfHeight + 30), new Vector2(HalfWidth * 2, 60));
        AddObstacle(new Vector2(-HalfWidth - 30, 0), new Vector2(60, HalfHeight * 2 + 120));
        AddObstacle(new Vector2(HalfWidth + 30, 0), new Vector2(60, HalfHeight * 2 + 120));

        foreach (House house in _houses)
        {
            Vector2 c = house.Center;
            AddObstacle(c + new Vector2(0, -38), new Vector2(128, 12));
            AddObstacle(c + new Vector2(-63, 4), new Vector2(12, 92));
            AddObstacle(c + new Vector2(63, 4), new Vector2(12, 92));
            AddObstacle(c + new Vector2(-49, 44), new Vector2(32, 12));
            AddObstacle(c + new Vector2(49, 44), new Vector2(32, 12));
        }

        foreach (Prop prop in _props)
        {
            if (prop.Kind == PropKind.Tree)
                AddObstacle(prop.Position + new Vector2(0, 8), new Vector2(prop.Size * 0.48f, prop.Size * 0.38f));
            else if (prop.Kind == PropKind.Rock)
                AddObstacle(prop.Position + new Vector2(0, 4), new Vector2(prop.Size * 0.75f, prop.Size * 0.55f));
        }
    }

    private void BuildInteriorCollisions()
    {
        AddObstacle(InteriorOrigin + new Vector2(0, -105), new Vector2(280, 20));
        AddObstacle(InteriorOrigin + new Vector2(-135, 0), new Vector2(20, 210));
        AddObstacle(InteriorOrigin + new Vector2(135, 0), new Vector2(20, 210));
        AddObstacle(InteriorOrigin + new Vector2(-91, 105), new Vector2(98, 20));
        AddObstacle(InteriorOrigin + new Vector2(91, 105), new Vector2(98, 20));
        AddObstacle(InteriorOrigin + new Vector2(-70, -30), new Vector2(70, 42));
        AddObstacle(InteriorOrigin + new Vector2(57, -12), new Vector2(42, 36));
    }

    private void AddObstacle(Vector2 position, Vector2 size)
    {
        var body = new StaticBody2D { Position = position };
        var collision = new CollisionShape2D
        {
            Shape = new RectangleShape2D { Size = size }
        };
        body.AddChild(collision);
        AddChild(body);
    }

    private void DrawGround()
    {
        DrawRect(new Rect2(-HalfWidth, -HalfHeight, HalfWidth * 2, HalfHeight * 2), GrassA);
        const int tile = 64;
        for (int y = -544; y < HalfHeight; y += tile)
        for (int x = -896; x < HalfWidth; x += tile)
        {
            int pattern = ((x / tile * 17 + y / tile * 31) & 7);
            if (pattern == 0 || pattern == 3)
                DrawRect(new Rect2(x, y, tile, tile), GrassB);
            else if (pattern == 5)
                DrawRect(new Rect2(x + 18, y + 22, 4, 3), GrassLight);
        }
    }

    private void DrawRoads()
    {
        foreach (Vector2[] road in _roads)
        {
            float width = road.Length > 5 ? 68 : 54;
            for (int i = 0; i < road.Length - 1; i++)
            {
                DrawThickSegment(road[i], road[i + 1], width + 10, PathEdge);
                DrawThickSegment(road[i], road[i + 1], width, PathColor);
            }
            foreach (Vector2 point in road)
            {
                DrawCircle(point, (width + 10) * 0.5f, PathEdge);
                DrawCircle(point, width * 0.5f, PathColor);
            }
        }

        // Little stepping stones add irregular texture along the main lane.
        for (int i = 0; i < 24; i++)
        {
            float x = -760 + i * 66;
            float y = 105 - x * 0.04f + Mathf.Sin(i * 0.8f) * 14;
            DrawRect(new Rect2(x, y, 12, 4), new Color("#d6bb8b"));
        }
    }

    private void DrawThickSegment(Vector2 from, Vector2 to, float width, Color color)
    {
        Vector2 side = (to - from).Normalized().Orthogonal() * width * 0.5f;
        DrawColoredPolygon(new[] { from + side, to + side, to - side, from - side }, color);
    }

    private void DrawHouse(House house)
    {
        Vector2 p = house.Center;
        // Soft shadow, warm plaster walls, timber trim, pitched roof and readable doorway.
        DrawRect(new Rect2(p.X - 76, p.Y - 39, 160, 98), new Color("#3a4d39"));
        DrawRect(new Rect2(p.X - 68, p.Y - 45, 136, 91), house.Wall);
        DrawRect(new Rect2(p.X - 68, p.Y - 45, 136, 8), new Color("#f3e0b9"));
        DrawColoredPolygon(new[]
        {
            p + new Vector2(-82, -39), p + new Vector2(0, -89),
            p + new Vector2(82, -39), p + new Vector2(70, -22), p + new Vector2(-70, -22)
        }, new Color("#593f38"));
        DrawColoredPolygon(new[]
        {
            p + new Vector2(-75, -42), p + new Vector2(0, -84),
            p + new Vector2(75, -42), p + new Vector2(65, -29), p + new Vector2(-65, -29)
        }, house.Roof);
        for (int i = -2; i <= 2; i++)
            DrawRect(new Rect2(p.X + i * 22 - 2, p.Y - 57 + Mathf.Abs(i) * 8, 4, 22), new Color(1.0f, 1.0f, 1.0f, 0.12f));

        DrawWindow(p + new Vector2(-43, -4));
        DrawWindow(p + new Vector2(43, -4));
        DrawRect(new Rect2(p.X - 16, p.Y + 11, 32, 36), new Color("#594333"));
        DrawRect(new Rect2(p.X - 11, p.Y + 16, 22, 31), new Color("#875b3f"));
        DrawRect(new Rect2(p.X + 6, p.Y + 29, 3, 3), new Color("#f2d27a"));
        DrawRect(new Rect2(p.X - 5, p.Y + 7, 10, 4), new Color("#f4e7c8"));
        DrawRect(new Rect2(p.X - 13, p.Y + 47, 26, 5), new Color("#70533c"));
        DrawRect(new Rect2(p.X - 20, p.Y + 52, 40, 5), new Color("#a3855d"));
    }

    private void DrawWindow(Vector2 p)
    {
        DrawRect(new Rect2(p.X - 12, p.Y - 12, 24, 26), new Color("#7b573b"));
        DrawRect(new Rect2(p.X - 9, p.Y - 9, 18, 20), new Color("#8dc4bf"));
        DrawRect(new Rect2(p.X - 2, p.Y - 9, 4, 20), new Color("#f3e2bb"));
        DrawRect(new Rect2(p.X - 9, p.Y - 1, 18, 4), new Color("#f3e2bb"));
        DrawRect(new Rect2(p.X - 15, p.Y + 14, 30, 4), new Color("#79543a"));
    }

    private void DrawTree(Prop prop)
    {
        Vector2 p = prop.Position;
        float s = prop.Size;
        DrawRect(new Rect2(p.X - s * 0.45f, p.Y + s * 0.22f, s * 0.95f, s * 0.5f), new Color(0.25f, 0.35f, 0.23f, 0.45f));
        DrawRect(new Rect2(p.X - 4, p.Y + 2, 9, s * 0.68f), new Color("#795338"));
        DrawRect(new Rect2(p.X - 3, p.Y + 4, 3, s * 0.48f), new Color("#a57448"));
        DrawRect(new Rect2(p.X - s * 0.5f + 4, p.Y - s * 0.42f + 7, s, s * 0.67f), new Color("#365c3c"));
        DrawRect(new Rect2(p.X - s * 0.52f, p.Y - s * 0.48f, s, s * 0.68f), prop.Variant == 1 ? new Color("#477a48") : new Color("#3e7044"));
        DrawRect(new Rect2(p.X - s * 0.29f, p.Y - s * 0.62f, s * 0.53f, s * 0.30f), new Color("#5c8b4e"));
        DrawRect(new Rect2(p.X - s * 0.32f, p.Y - s * 0.20f, 6, 5), new Color("#79a457"));
        DrawRect(new Rect2(p.X + s * 0.20f, p.Y - s * 0.38f, 5, 5), new Color("#72964f"));
    }

    private void DrawBush(Prop prop)
    {
        Vector2 p = prop.Position;
        float s = prop.Size;
        DrawRect(new Rect2(p.X - s * 0.55f + 3, p.Y - s * 0.18f + 5, s * 1.12f, s * 0.55f), new Color("#3a5c3e"));
        DrawRect(new Rect2(p.X - s * 0.55f, p.Y - s * 0.26f, s * 0.55f, s * 0.54f), new Color("#4f824d"));
        DrawRect(new Rect2(p.X - s * 0.10f, p.Y - s * 0.38f, s * 0.60f, s * 0.63f), prop.Variant == 2 ? new Color("#638e4d") : new Color("#57854b"));
        DrawRect(new Rect2(p.X - 4, p.Y - s * 0.18f, 5, 4), new Color("#8eae5b"));
        if (prop.Variant == 0)
            DrawRect(new Rect2(p.X + s * 0.22f, p.Y, 4, 4), new Color("#d98a9a"));
    }

    private void DrawFlowers(Prop prop)
    {
        Vector2 p = prop.Position;
        Color[] petals = { new("#f4d77c"), new("#efb2bd"), new("#f4eee0"), new("#d4a8e8") };
        int colorIndex = prop.Variant % petals.Length;
        for (int i = 0; i < 7; i++)
        {
            int x = (i * 13 + prop.Variant * 7) % 25 - 12;
            int y = (i * 9 + prop.Variant * 11) % 19 - 9;
            DrawRect(new Rect2(p.X + x, p.Y + y, 4, 4), new Color("#3b7044"));
            DrawRect(new Rect2(p.X + x + 1, p.Y + y - 2, 3, 3), petals[(colorIndex + i / 2) % petals.Length]);
            DrawRect(new Rect2(p.X + x + 2, p.Y + y - 1, 1, 1), new Color("#fff0b8"));
        }
    }

    private void DrawRock(Prop prop)
    {
        Vector2 p = prop.Position;
        float s = prop.Size;
        DrawRect(new Rect2(p.X - s * 0.48f + 4, p.Y - s * 0.35f + 6, s, s * 0.72f), new Color("#57645a"));
        DrawRect(new Rect2(p.X - s * 0.5f, p.Y - s * 0.43f, s, s * 0.68f), prop.Variant == 1 ? new Color("#9ca394") : new Color("#899386"));
        DrawRect(new Rect2(p.X - s * 0.26f, p.Y - s * 0.36f, s * 0.35f, 4), new Color("#c1c5ad"));
        DrawRect(new Rect2(p.X + s * 0.22f, p.Y - s * 0.1f, 4, 5), new Color("#737c70"));
    }

    private void DrawMapEdge()
    {
        Color edge = new("#344e3b");
        DrawRect(new Rect2(-HalfWidth, -HalfHeight, HalfWidth * 2, 12), edge);
        DrawRect(new Rect2(-HalfWidth, HalfHeight - 12, HalfWidth * 2, 12), edge);
        DrawRect(new Rect2(-HalfWidth, -HalfHeight, 12, HalfHeight * 2), edge);
        DrawRect(new Rect2(HalfWidth - 12, -HalfHeight, 12, HalfHeight * 2), edge);
        for (int i = 0; i < 16; i++)
        {
            float x = -850 + i * 112;
            DrawRect(new Rect2(x, -HalfHeight + 12, 22, 5), new Color("#82945a"));
            DrawRect(new Rect2(x + 40, HalfHeight - 18, 27, 5), new Color("#82945a"));
        }
    }

    private void DrawInterior()
    {
        Vector2 o = InteriorOrigin;
        DrawRect(new Rect2(o.X - 142, o.Y - 112, 284, 224), new Color("#453e36"));
        DrawRect(new Rect2(o.X - 128, o.Y - 96, 256, 192), new Color("#d9bd8c"));
        // Plank floor with alternating warm tones.
        for (int y = -88; y < 92; y += 18)
        {
            DrawRect(new Rect2(o.X - 124, o.Y + y, 248, 2), new Color("#b99468"));
            for (int x = -116 + ((y / 18) & 1) * 24; x < 124; x += 48)
                DrawRect(new Rect2(o.X + x, o.Y + y + 2, 2, 16), new Color("#c5a476"));
        }
        DrawRect(new Rect2(o.X - 42, o.Y - 8, 84, 68), new Color("#b9574d"));
        DrawRect(new Rect2(o.X - 34, o.Y, 68, 52), new Color("#d9826a"));
        DrawRect(new Rect2(o.X - 30, o.Y + 3, 60, 6), new Color("#ead3a2"));
        // Bed and quilt.
        DrawRect(new Rect2(o.X - 110, o.Y - 65, 76, 48), new Color("#72513b"));
        DrawRect(new Rect2(o.X - 105, o.Y - 60, 66, 38), new Color("#e8dfc7"));
        DrawRect(new Rect2(o.X - 105, o.Y - 39, 66, 17), new Color("#547e76"));
        DrawRect(new Rect2(o.X - 100, o.Y - 57, 24, 12), new Color("#f7e9ce"));
        // Table, mug, chair, and a little bookcase.
        DrawRect(new Rect2(o.X + 34, o.Y - 42, 46, 8), new Color("#72513b"));
        DrawRect(new Rect2(o.X + 39, o.Y - 34, 5, 27), new Color("#604631"));
        DrawRect(new Rect2(o.X + 70, o.Y - 34, 5, 27), new Color("#604631"));
        DrawRect(new Rect2(o.X + 50, o.Y - 48, 8, 6), new Color("#f0eee2"));
        DrawRect(new Rect2(o.X + 58, o.Y - 46, 3, 3), new Color("#d08a54"));
        DrawRect(new Rect2(o.X + 83, o.Y + 27, 28, 53), new Color("#76533a"));
        DrawRect(new Rect2(o.X + 87, o.Y + 32, 20, 3), new Color("#c69a62"));
        DrawRect(new Rect2(o.X + 87, o.Y + 46, 20, 3), new Color("#c69a62"));
        DrawRect(new Rect2(o.X + 87, o.Y + 61, 20, 3), new Color("#c69a62"));
        DrawRect(new Rect2(o.X - 18, o.Y - 91, 36, 13), new Color("#6f5541"));
        DrawRect(new Rect2(o.X - 12, o.Y - 88, 24, 5), new Color("#87a59a"));
        // Front door and welcome mat.
        DrawRect(new Rect2(o.X - 18, o.Y + 79, 36, 17), new Color("#79543a"));
        DrawRect(new Rect2(o.X - 12, o.Y + 83, 24, 13), new Color("#a2734c"));
        DrawRect(new Rect2(o.X - 27, o.Y + 72, 54, 8), new Color("#e4cfaa"));
        DrawRect(new Rect2(o.X + 7, o.Y + 88, 3, 3), new Color("#f1d477"));
    }

    private void BuildHud()
    {
        var layer = new CanvasLayer { Name = "HUD" };
        AddChild(layer);
        var panel = new PanelContainer
        {
            Position = new Vector2(16, 16),
            CustomMinimumSize = new Vector2(390, 112),
            MouseFilter = Control.MouseFilterEnum.Ignore
        };
        panel.AddThemeStyleboxOverride("panel", new StyleBoxFlat
        {
            BgColor = new Color(0.08f, 0.10f, 0.09f, 0.90f),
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
        stack.AddThemeConstantOverride("separation", 3);
        panel.AddChild(stack);
        var title = new Label { Text = "ТИХАЯ ДОЛИНА", MouseFilter = Control.MouseFilterEnum.Ignore };
        title.AddThemeColorOverride("font_color", new Color("#f4e5b8"));
        title.AddThemeFontSizeOverride("font_size", 18);
        stack.AddChild(title);
        var controls = new Label
        {
            Text = "WASD / стрелки — идти     Shift — бежать\nКолесо / + и − — масштаб     E — войти / выйти",
            MouseFilter = Control.MouseFilterEnum.Ignore
        };
        controls.AddThemeColorOverride("font_color", new Color("#d5dfcf"));
        controls.AddThemeFontSizeOverride("font_size", 12);
        stack.AddChild(controls);
        _status = new Label { Text = "Исследуй долину и найди дом", MouseFilter = Control.MouseFilterEnum.Ignore };
        _status.AddThemeColorOverride("font_color", new Color("#b7df91"));
        _status.AddThemeFontSizeOverride("font_size", 12);
        stack.AddChild(_status);
        layer.AddChild(panel);
    }

    private int GetNearbyHouse()
    {
        for (int i = 0; i < _houses.Length; i++)
            if (_player.GlobalPosition.DistanceTo(_houses[i].DoorPosition) < 82)
                return i;
        return -1;
    }

    private void TryInteractWithHouse()
    {
        if (_insideHouse)
        {
            Vector2 exitDoor = InteriorOrigin + new Vector2(0, 87);
            if (_player.GlobalPosition.DistanceTo(exitDoor) < 66)
            {
                _insideHouse = false;
                _player.GlobalPosition = _houses[_currentHouse].DoorPosition + new Vector2(0, 23);
                _player.Velocity = Vector2.Zero;
                _camera.SetMapBounds(-HalfWidth, HalfWidth, -HalfHeight, HalfHeight);
                _camera.SnapToTarget();
                QueueRedraw();
            }
            return;
        }

        int houseIndex = GetNearbyHouse();
        if (houseIndex < 0) return;

        _currentHouse = houseIndex;
        _insideHouse = true;
        _player.GlobalPosition = InteriorOrigin;
        _player.Velocity = Vector2.Zero;
        _camera.SetMapBounds(InteriorOrigin.X - 145, InteriorOrigin.X + 145, InteriorOrigin.Y - 115, InteriorOrigin.Y + 115);
        _camera.SnapToTarget();
        QueueRedraw();
    }

    private bool IsNearHouse(Vector2 position, float margin)
    {
        foreach (House house in _houses)
            if (Mathf.Abs(position.X - house.Center.X) < 75 + margin && Mathf.Abs(position.Y - house.Center.Y) < 70 + margin)
                return true;
        return false;
    }

    private bool IsNearRoad(Vector2 point, float distance)
    {
        foreach (Vector2[] road in _roads)
        for (int i = 0; i < road.Length - 1; i++)
        {
            Vector2 segment = road[i + 1] - road[i];
            float t = Mathf.Clamp((point - road[i]).Dot(segment) / segment.LengthSquared(), 0, 1);
            if (point.DistanceTo(road[i] + segment * t) < distance)
                return true;
        }
        return false;
    }
}
