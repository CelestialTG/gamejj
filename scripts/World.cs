using Godot;
using System;
using System.Collections.Generic;

public partial class World : Node2D
{
    private const float HalfWidth = 900.0f;
    private const float HalfHeight = 560.0f;
    private static readonly Vector2 InteriorOrigin = new(2600, 0);
    private static readonly Vector2 PondCenter = new(-710, -255);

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
    private Label _debugLabel = null!;
    private MapOverlay _mapOverlay = null!;
    private bool _mapOpen;
    private bool _debugVisible = true;
    private float _debugUpdateClock;
    private bool _insideHouse;
    private bool _inBush;
    private int _currentHouse;
    private int _mapSeed;

    private enum PropKind { Tree, Bush, Flowers, Rock, TallGrass, Mountain }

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
        BuildMapOverlay();
        _camera.SetMapBounds(-HalfWidth, HalfWidth, -HalfHeight, HalfHeight);
        QueueRedraw();
    }

    public override void _Process(double delta)
    {
        _inBush = !_insideHouse && IsPlayerInBush();
        _player.SetBushSlow(_inBush);

        if (_insideHouse)
            _status.Text = $"{_houses[_currentHouse].Name}  ·  E у двери — выйти";
        else
        {
            int nearbyHouse = GetNearbyHouse();
            if (nearbyHouse >= 0)
                _status.Text = $"{_houses[nearbyHouse].Name}  ·  нажми E, чтобы войти";
            else if (_inBush)
                _status.Text = "Густой куст замедляет движение";
            else
                _status.Text = "Луга, леса и каменистые холмы — исследуй долину";
        }

        if (_mapOpen)
            _mapOverlay.UpdatePlayer(GetMapMarkerPosition(), _insideHouse);

        _debugUpdateClock += (float)delta;
        if (_debugUpdateClock >= 0.2f)
        {
            _debugUpdateClock = 0;
            UpdateDebugInfo();
        }
    }

    public override void _UnhandledInput(InputEvent @event)
    {
        if (@event is not InputEventKey key || !key.Pressed || key.Echo) return;
        Key pressedKey = key.PhysicalKeycode == Key.None ? key.Keycode : key.PhysicalKeycode;

        if (pressedKey == Key.G)
        {
            SetMapOpen(!_mapOpen);
            return;
        }
        if (pressedKey == Key.Escape && _mapOpen)
        {
            SetMapOpen(false);
            return;
        }
        if (pressedKey == Key.F3)
        {
            _debugVisible = !_debugVisible;
            _debugLabel.Visible = _debugVisible;
            return;
        }
        if (pressedKey == Key.E && !_mapOpen)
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
        DrawBiomeGround();
        DrawMountains();
        DrawPond();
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
                case PropKind.TallGrass: DrawTallGrass(prop); break;
            }
        }
        DrawMapEdge();
    }

    private void GenerateMap()
    {
        _mapSeed = (int)(DateTime.UtcNow.Ticks & 0x7fffffff);
        var random = new Random(_mapSeed);

        // Forest: tightly grouped trees and oversized undergrowth along the west side.
        for (int cluster = 0; cluster < 16; cluster++)
        {
            var center = new Vector2(random.Next(-835, -485), random.Next(-445, 465));
            int count = random.Next(5, 10);
            for (int i = 0; i < count; i++)
            {
                var p = center + new Vector2(random.Next(-68, 69), random.Next(-62, 63));
                AddGeneratedProp(p, i % 4 == 0 ? PropKind.Bush : PropKind.Tree, random);
            }
        }

        // Wildflower meadows appear as clear, colorful patches rather than random single dots.
        for (int cluster = 0; cluster < 13; cluster++)
        {
            var center = new Vector2(random.Next(-300, 370), random.Next(130, 490));
            int count = random.Next(5, 11);
            for (int i = 0; i < count; i++)
            {
                var p = center + new Vector2(random.Next(-56, 57), random.Next(-42, 43));
                AddGeneratedProp(p, PropKind.Flowers, random);
            }
        }

        // Dry eastern steppe: golden grass, low shrubs, occasional boulders and blooms.
        for (int cluster = 0; cluster < 14; cluster++)
        {
            var center = new Vector2(random.Next(470, 850), random.Next(-310, 485));
            int count = random.Next(5, 10);
            for (int i = 0; i < count; i++)
            {
                var p = center + new Vector2(random.Next(-66, 67), random.Next(-55, 56));
                int roll = random.Next(0, 10);
                PropKind kind = roll < 6 ? PropKind.TallGrass : roll < 8 ? PropKind.Bush : roll == 8 ? PropKind.Rock : PropKind.Flowers;
                AddGeneratedProp(p, kind, random);
            }
        }

        // The rocky north ridge is a chain of large, walk-blocking peaks.
        for (int i = 0; i < 8; i++)
        {
            float x = -760 + i * 205 + random.Next(-30, 31);
            float y = -475 + random.Next(-28, 24);
            _props.Add(new Prop(new Vector2(x, y), random.Next(112, 158), random.Next(0, 3), PropKind.Mountain));
        }

        // A few loose stones and grass clumps soften the transitions between biomes.
        for (int i = 0; i < 35; i++)
        {
            var p = new Vector2(random.Next(-820, 841), random.Next(-350, 500));
            if (p.DistanceTo(PondCenter) < 150 || IsNearHouse(p, 90) || IsNearRoad(p, 58) || p.Length() < 170)
                continue;
            PropKind kind = i % 3 == 0 ? PropKind.Rock : PropKind.TallGrass;
            AddGeneratedProp(p, kind, random);
        }
    }

    private void AddGeneratedProp(Vector2 position, PropKind kind, Random random)
    {
        if (position.X < -HalfWidth + 30 || position.X > HalfWidth - 30 ||
            position.Y < -HalfHeight + 25 || position.Y > HalfHeight - 25 ||
            position.Y < -420 || position.Length() < 150 || IsNearHouse(position, 100) || IsNearRoad(position, 44) ||
            position.DistanceTo(PondCenter) < 142)
            return;

        int size = kind switch
        {
            PropKind.Bush => random.Next(42, 61),
            PropKind.Tree => random.Next(27, 43),
            PropKind.Flowers => random.Next(25, 42),
            PropKind.Rock => random.Next(20, 34),
            PropKind.TallGrass => random.Next(28, 46),
            _ => random.Next(20, 30)
        };
        foreach (Prop existing in _props)
        {
            if (existing.Kind == PropKind.Mountain) continue;
            float minimumGap = (existing.Size + size) * 0.28f;
            if (position.DistanceTo(existing.Position) < minimumGap) return;
        }
        _props.Add(new Prop(position, size, random.Next(0, 4), kind));
    }

    private void BuildCollisions()
    {
        AddObstacle(new Vector2(0, -HalfHeight - 30), new Vector2(HalfWidth * 2, 60));
        AddObstacle(new Vector2(0, HalfHeight + 30), new Vector2(HalfWidth * 2, 60));
        AddObstacle(new Vector2(-HalfWidth - 30, 0), new Vector2(60, HalfHeight * 2 + 120));
        AddObstacle(new Vector2(HalfWidth + 30, 0), new Vector2(60, HalfHeight * 2 + 120));
        AddObstacle(PondCenter, new Vector2(196, 124));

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
            else if (prop.Kind == PropKind.Mountain)
                AddObstacle(prop.Position + new Vector2(0, prop.Size * 0.25f), new Vector2(prop.Size * 0.82f, prop.Size * 0.38f));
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

    private void DrawBiomeGround()
    {
        // Broad, readable regions give the little map a stronger sense of place.
        DrawColoredPolygon(new[]
        {
            new Vector2(-900, -560), new Vector2(-360, -560), new Vector2(-405, -360),
            new Vector2(-470, -250), new Vector2(-430, -95), new Vector2(-510, 30),
            new Vector2(-475, 190), new Vector2(-560, 365), new Vector2(-530, 560),
            new Vector2(-900, 560)
        }, new Color("#537448"));

        // Golden steppe in the east, broken into soft, irregular grassland edges.
        DrawColoredPolygon(new[]
        {
            new Vector2(330, 560), new Vector2(380, 430), new Vector2(345, 305),
            new Vector2(450, 205), new Vector2(600, 190), new Vector2(690, 235),
            new Vector2(900, 205), new Vector2(900, 560)
        }, new Color("#a2a05c"));
        DrawColoredPolygon(new[]
        {
            new Vector2(405, 560), new Vector2(455, 415), new Vector2(610, 355),
            new Vector2(720, 385), new Vector2(900, 345), new Vector2(900, 560)
        }, new Color("#b3a660"));
        for (int i = 0; i < 42; i++)
        {
            float x = 430 + (i * 83 % 430);
            float y = 240 + (i * 47 % 280);
            DrawRect(new Rect2(x, y, 8 + i % 5, 3), i % 2 == 0 ? new Color("#c0b36b") : new Color("#8f9556"));
        }

        // Flower-field base: the flower clusters on top make this patch pop at a glance.
        DrawColoredPolygon(new[]
        {
            new Vector2(-280, 560), new Vector2(-250, 390), new Vector2(-150, 315),
            new Vector2(10, 350), new Vector2(120, 300), new Vector2(300, 360),
            new Vector2(355, 560)
        }, new Color("#71915a"));
        for (int i = 0; i < 28; i++)
        {
            float x = -230 + (i * 61 % 520);
            float y = 360 + (i * 37 % 155);
            DrawRect(new Rect2(x, y, 5, 4), i % 3 == 0 ? new Color("#d79bad") : new Color("#e7d37f"));
        }

        // Rocky highland foothills beneath the mountain ridge.
        DrawColoredPolygon(new[]
        {
            new Vector2(-900, -560), new Vector2(900, -560), new Vector2(900, -405),
            new Vector2(700, -370), new Vector2(480, -405), new Vector2(260, -365),
            new Vector2(20, -405), new Vector2(-230, -370), new Vector2(-480, -410),
            new Vector2(-700, -385), new Vector2(-900, -420)
        }, new Color("#818875"));
        for (int i = 0; i < 44; i++)
        {
            float x = -850 + (i * 97 % 1700);
            float y = -395 - (i * 31 % 105);
            DrawRect(new Rect2(x, y, 10 + i % 9, 5), i % 2 == 0 ? new Color("#999b8a") : new Color("#70796e"));
        }
    }

    private void DrawMountains()
    {
        foreach (Prop mountain in _props)
        {
            if (mountain.Kind != PropKind.Mountain) continue;
            Vector2 p = mountain.Position;
            float w = mountain.Size;
            float h = mountain.Size * 0.88f;
            Vector2 peak = p + new Vector2(0, -h * 0.58f);
            Vector2 left = p + new Vector2(-w * 0.56f, h * 0.34f);
            Vector2 right = p + new Vector2(w * 0.56f, h * 0.34f);
            DrawColoredPolygon(new[]
            {
                left + new Vector2(12, 9), peak + new Vector2(12, 9), right + new Vector2(12, 9),
                p + new Vector2(w * 0.48f, h * 0.42f), p + new Vector2(-w * 0.48f, h * 0.42f)
            }, new Color("#555e58"));
            DrawColoredPolygon(new[] { left, peak, right }, mountain.Variant == 1 ? new Color("#747e78") : new Color("#68746f"));
            DrawColoredPolygon(new[]
            {
                left, peak, p + new Vector2(0, h * 0.12f), p + new Vector2(-w * 0.14f, h * 0.02f),
                p + new Vector2(-w * 0.28f, h * 0.19f)
            }, new Color("#89928a"));
            DrawColoredPolygon(new[]
            {
                peak, right, p + new Vector2(w * 0.30f, h * 0.18f), p + new Vector2(w * 0.16f, h * 0.04f),
                p + new Vector2(0, h * 0.12f)
            }, new Color("#59655f"));
            DrawColoredPolygon(new[]
            {
                peak + new Vector2(0, 8), p + new Vector2(-w * 0.22f, -h * 0.04f),
                p + new Vector2(-w * 0.09f, h * 0.04f), p + new Vector2(0, -h * 0.01f),
                p + new Vector2(w * 0.11f, h * 0.06f), p + new Vector2(w * 0.21f, -h * 0.05f)
            }, new Color("#e5e5d4"));
            DrawRect(new Rect2(p.X - w * 0.31f, p.Y + h * 0.12f, w * 0.16f, 5), new Color("#a29b83"));
        }
    }

    private void DrawPond()
    {
        Vector2 p = PondCenter;
        Vector2[] shore =
        {
            p + new Vector2(-115, -8), p + new Vector2(-92, -55), p + new Vector2(-38, -76),
            p + new Vector2(25, -70), p + new Vector2(91, -41), p + new Vector2(113, 4),
            p + new Vector2(83, 50), p + new Vector2(23, 67), p + new Vector2(-45, 58),
            p + new Vector2(-100, 39)
        };
        Vector2[] water =
        {
            p + new Vector2(-99, -7), p + new Vector2(-77, -43), p + new Vector2(-33, -61),
            p + new Vector2(25, -57), p + new Vector2(77, -34), p + new Vector2(96, 4),
            p + new Vector2(70, 39), p + new Vector2(18, 53), p + new Vector2(-42, 46),
            p + new Vector2(-83, 30)
        };
        DrawColoredPolygon(shore, new Color("#b5a071"));
        DrawColoredPolygon(water, new Color("#4d9290"));
        DrawColoredPolygon(new[]
        {
            p + new Vector2(-55, -35), p + new Vector2(-16, -50), p + new Vector2(28, -44),
            p + new Vector2(50, -31), p + new Vector2(5, -34), p + new Vector2(-23, -26)
        }, new Color("#79b7aa"));
        DrawRect(new Rect2(p.X - 35, p.Y + 5, 42, 4), new Color("#6daaa0"));
        for (int i = 0; i < 9; i++)
        {
            float x = p.X - 116 + i * 27;
            float y = p.Y + (i % 2 == 0 ? -69 : 65);
            DrawRect(new Rect2(x, y, 3, 16), new Color("#557949"));
            DrawRect(new Rect2(x + 4, y + 3, 3, 12), new Color("#79985a"));
        }
    }

    private void DrawRoads()
    {
        var detail = new Random(1403);
        foreach (Vector2[] road in _roads)
        {
            float width = road.Length > 5 ? 68 : 54;
            for (int i = 0; i < road.Length - 1; i++)
            {
                Vector2 from = road[i];
                Vector2 to = road[i + 1];
                Vector2 segment = to - from;
                Vector2 side = segment.Normalized().Orthogonal();
                DrawThickSegment(from, to, width + 16, new Color("#806746"));
                DrawThickSegment(from, to, width + 8, PathEdge);
                DrawThickSegment(from, to, width, PathColor);
                DrawThickSegment(from, to, width - 20, new Color("#d1b487"));

                // Pebbles, wheel ruts and grass tufts are scattered along every bend.
                int marks = Mathf.Max(2, Mathf.RoundToInt(segment.Length() / 31.0f));
                for (int j = 1; j < marks; j++)
                {
                    float t = j / (float)marks;
                    Vector2 point = from + segment * t;
                    float offset = detail.Next(-18, 19);
                    Vector2 stone = point + side * offset;
                    Color pebble = detail.Next(0, 3) == 0 ? new Color("#a88b63") : new Color("#dcc49a");
                    DrawRect(new Rect2(stone.X, stone.Y, detail.Next(4, 10), detail.Next(3, 6)), pebble);
                    if (j % 2 == 0)
                    {
                        Vector2 tuft = point + side * (width * 0.5f + detail.Next(8, 23));
                        DrawRect(new Rect2(tuft.X, tuft.Y, 4, detail.Next(5, 10)), new Color("#537449"));
                        DrawRect(new Rect2(tuft.X + 5, tuft.Y + 2, 3, 5), new Color("#789354"));
                    }
                }
            }
            foreach (Vector2 point in road)
            {
                DrawCircle(point, (width + 16) * 0.5f, new Color("#806746"));
                DrawCircle(point, (width + 8) * 0.5f, PathEdge);
                DrawCircle(point, width * 0.5f, PathColor);
                DrawCircle(point, (width - 20) * 0.5f, new Color("#d1b487"));
            }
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
        Color crown = prop.Variant switch
        {
            0 => new Color("#3e7044"),
            1 => new Color("#477a48"),
            2 => new Color("#587d43"),
            _ => new Color("#36705c")
        };
        Color highlight = prop.Variant == 2 ? new Color("#9a9b51") : new Color("#6c9851");
        DrawRect(new Rect2(p.X - s * 0.45f, p.Y + s * 0.22f, s * 0.95f, s * 0.5f), new Color(0.25f, 0.35f, 0.23f, 0.45f));
        DrawRect(new Rect2(p.X - 4, p.Y + 2, 9, s * 0.68f), new Color("#795338"));
        DrawRect(new Rect2(p.X - 3, p.Y + 4, 3, s * 0.48f), new Color("#a57448"));
        DrawRect(new Rect2(p.X - s * 0.5f + 4, p.Y - s * 0.42f + 7, s, s * 0.67f), new Color("#365c3c"));
        DrawRect(new Rect2(p.X - s * 0.52f, p.Y - s * 0.48f, s, s * 0.68f), crown);
        DrawRect(new Rect2(p.X - s * 0.29f, p.Y - s * 0.62f, s * 0.53f, s * 0.30f), highlight);
        DrawRect(new Rect2(p.X - s * 0.32f, p.Y - s * 0.20f, 6, 5), new Color("#79a457"));
        DrawRect(new Rect2(p.X + s * 0.20f, p.Y - s * 0.38f, 5, 5), prop.Variant == 3 ? new Color("#89ae5e") : highlight);
        if (prop.Variant == 2)
        {
            DrawRect(new Rect2(p.X - s * 0.12f, p.Y - s * 0.34f, 4, 4), new Color("#ce8b76"));
            DrawRect(new Rect2(p.X + s * 0.12f, p.Y - s * 0.08f, 4, 4), new Color("#ce8b76"));
        }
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

    private void DrawTallGrass(Prop prop)
    {
        Vector2 p = prop.Position;
        float s = prop.Size;
        Color shade = prop.Variant % 2 == 0 ? new Color("#b5a85f") : new Color("#9b9e58");
        DrawRect(new Rect2(p.X - s * 0.38f, p.Y + s * 0.18f, s * 0.82f, 4), new Color("#6e7d4b"));
        for (int i = 0; i < 7; i++)
        {
            float x = p.X - s * 0.34f + i * s * 0.105f;
            float height = s * (0.28f + (i % 3) * 0.055f);
            DrawRect(new Rect2(x, p.Y - height, 3, height), shade);
            DrawRect(new Rect2(x - 3, p.Y - height + 2, 5, 3), new Color("#d2c071"));
        }
        DrawRect(new Rect2(p.X - 5, p.Y - s * 0.48f, 4, 4), new Color("#e1d080"));
        DrawRect(new Rect2(p.X + 8, p.Y - s * 0.34f, 4, 4), new Color("#e1d080"));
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
            Text = "WASD / стрелки — идти   Shift — бег\nКолесо / +/− — зум   E — двери\nG — карта   F3 — отладка",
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

        var debugPanel = new PanelContainer
        {
            AnchorLeft = 1,
            AnchorRight = 1,
            OffsetLeft = -334,
            OffsetRight = -16,
            OffsetTop = 16,
            OffsetBottom = 177,
            MouseFilter = Control.MouseFilterEnum.Ignore
        };
        debugPanel.AddThemeStyleboxOverride("panel", new StyleBoxFlat
        {
            BgColor = new Color(0.035f, 0.05f, 0.045f, 0.88f),
            CornerRadiusTopLeft = 7,
            CornerRadiusTopRight = 7,
            CornerRadiusBottomLeft = 7,
            CornerRadiusBottomRight = 7,
            ContentMarginLeft = 11,
            ContentMarginTop = 8,
            ContentMarginRight = 11,
            ContentMarginBottom = 8
        });
        var debugStack = new VBoxContainer();
        debugStack.AddThemeConstantOverride("separation", 2);
        var debugTitle = new Label { Text = "DEBUG  ·  F3 скрыть", MouseFilter = Control.MouseFilterEnum.Ignore };
        debugTitle.AddThemeColorOverride("font_color", new Color("#b9df93"));
        debugTitle.AddThemeFontSizeOverride("font_size", 12);
        debugStack.AddChild(debugTitle);
        _debugLabel = new Label { Text = "Сбор статистики…", MouseFilter = Control.MouseFilterEnum.Ignore };
        _debugLabel.AddThemeColorOverride("font_color", new Color("#e0e6dc"));
        _debugLabel.AddThemeFontSizeOverride("font_size", 11);
        debugStack.AddChild(_debugLabel);
        debugPanel.AddChild(debugStack);
        layer.AddChild(debugPanel);
    }

    private void BuildMapOverlay()
    {
        var mapLayer = new CanvasLayer { Name = "MapLayer", Layer = 20 };
        _mapOverlay = new MapOverlay { Name = "MapOverlay", Visible = false };
        mapLayer.AddChild(_mapOverlay);
        AddChild(mapLayer);
    }

    private void SetMapOpen(bool open)
    {
        _mapOpen = open;
        _mapOverlay.Visible = open;
        _player.SetMovementLocked(open);
        if (open)
        {
            _player.Velocity = Vector2.Zero;
            _mapOverlay.UpdatePlayer(GetMapMarkerPosition(), _insideHouse);
        }
    }

    private void UpdateDebugInfo()
    {
        double fps = Engine.GetFramesPerSecond();
        double processMs = Performance.GetMonitor(Performance.Monitor.TimeProcess) * 1000.0;
        double physicsMs = Performance.GetMonitor(Performance.Monitor.TimePhysicsProcess) * 1000.0;
        double drawCalls = Performance.GetMonitor(Performance.Monitor.RenderTotalDrawCallsInFrame);
        double objects = Performance.GetMonitor(Performance.Monitor.ObjectCount);
        double memoryMb = OS.GetStaticMemoryUsage() / (1024.0 * 1024.0);
        double frameMs = fps > 0 ? 1000.0 / fps : 0;
        float speedMultiplier = _inBush ? 0.48f : 1.0f;
        string mode = _insideHouse ? "в доме" : _mapOpen ? "карта" : "исследование";

        _debugLabel.Text =
            $"FPS {fps:0}  ·  кадр {frameMs:0.0} ms\n" +
            $"Процесс {processMs:0.00} ms  ·  физика {physicsMs:0.00} ms\n" +
            $"RAM {memoryMb:0.0} MB  ·  объекты {objects:0}  ·  узлы {GetTree().GetNodeCount()}\n" +
            $"Draw calls {drawCalls:0}  ·  zoom {_camera.Zoom.X:0.00}x\n" +
            $"Игрок {_player.GlobalPosition.X:0}, {_player.GlobalPosition.Y:0}  ·  {GetBiomeName(_player.GlobalPosition)}\n" +
            $"Состояние: {mode}  ·  скорость x{speedMultiplier:0.00}\n" +
            $"Seed карты: {_mapSeed}";
        Color fpsColor = fps >= 55 ? new Color("#b9df93") : fps >= 30 ? new Color("#f1d477") : new Color("#ed9289");
        _debugLabel.AddThemeColorOverride("font_color", fpsColor);
    }

    private string GetBiomeName(Vector2 position)
    {
        if (_insideHouse) return _houses[_currentHouse].Name;
        if (position.DistanceTo(PondCenter) < 150) return "пруд";
        if (position.Y < -385) return "горный хребет";
        if (position.X < -480) return "лес";
        if (position.X > 340 && position.Y > 180) return "степь";
        if (position.Y > 300 && position.X > -300 && position.X < 360) return "цветочная поляна";
        return "луг";
    }

    private Vector2 GetMapMarkerPosition()
    {
        return _insideHouse ? _houses[_currentHouse].DoorPosition : _player.GlobalPosition;
    }

    private bool IsPlayerInBush()
    {
        foreach (Prop prop in _props)
        {
            if (prop.Kind == PropKind.Bush && _player.GlobalPosition.DistanceTo(prop.Position) < prop.Size * 0.86f)
                return true;
        }
        return false;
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
