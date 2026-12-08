using Godot;

public partial class PlayerController : CharacterBody2D
{
    private const int FrameWidth = 24;
    private const int FrameHeight = 32;
    private const float WalkSpeed = 82.0f;
    private const float RunSpeed = 145.0f;

    private Sprite2D _sprite = null!;
    private float _animationClock;
    private float _terrainSpeedMultiplier = 1.0f;
    private bool _movementLocked;
    private int _facingRow; // down, left, right, up

    public override void _Ready()
    {
        _sprite = GetNode<Sprite2D>("Sprite2D");
        SetPhysicsProcess(true);
    }

    public void SetBushSlow(bool slowed)
    {
        _terrainSpeedMultiplier = slowed ? 0.48f : 1.0f;
    }

    public void SetMovementLocked(bool locked)
    {
        _movementLocked = locked;
        if (locked) Velocity = Vector2.Zero;
    }

    public override void _PhysicsProcess(double delta)
    {
        if (_movementLocked)
        {
            Velocity = Vector2.Zero;
            UpdateAnimation((float)delta, false, false);
            return;
        }

        Vector2 direction = Vector2.Zero;
        if (Input.IsPhysicalKeyPressed(Key.A) || Input.IsKeyPressed(Key.Left)) direction.X -= 1;
        if (Input.IsPhysicalKeyPressed(Key.D) || Input.IsKeyPressed(Key.Right)) direction.X += 1;
        if (Input.IsPhysicalKeyPressed(Key.W) || Input.IsKeyPressed(Key.Up)) direction.Y -= 1;
        if (Input.IsPhysicalKeyPressed(Key.S) || Input.IsKeyPressed(Key.Down)) direction.Y += 1;

        bool running = Input.IsKeyPressed(Key.Shift);
        if (direction.LengthSquared() > 0)
        {
            direction = direction.Normalized();
            // Keep the last facing direction when moving diagonally.
            if (Mathf.Abs(direction.X) > Mathf.Abs(direction.Y))
                _facingRow = direction.X < 0 ? 1 : 2;
            else
                _facingRow = direction.Y < 0 ? 3 : 0;
        }

        Velocity = direction * (running ? RunSpeed : WalkSpeed) * _terrainSpeedMultiplier;
        MoveAndSlide();
        UpdateAnimation((float)delta, direction.LengthSquared() > 0, running);
    }

    private void UpdateAnimation(float delta, bool moving, bool running)
    {
        int frame;
        if (!moving)
        {
            _animationClock = 0;
            frame = 0;
        }
        else
        {
            _animationClock += delta;
            int phase = (int)(_animationClock / (running ? 0.16f : 0.23f)) % 4;
            frame = (running ? 5 : 1) + phase;
        }

        _sprite.RegionRect = new Rect2(frame * FrameWidth, _facingRow * FrameHeight, FrameWidth, FrameHeight);
    }
}
