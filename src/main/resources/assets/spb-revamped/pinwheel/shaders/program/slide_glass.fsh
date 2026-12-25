uniform sampler2D Sampler0;

in vec2 texCoord0;

out vec4 fragColor;

// How much of the light in it is seen
const float STRENGTH = 0.35;

// Goes on top of the lit picture, like the tubes of the lamps: glass is seen by the light in it, however dark the level
void main() {
    fragColor = texture(Sampler0, texCoord0);
    // Clear glass leaves no trace at all: there are no puddles where something shines
    if (fragColor.a < 0.08) discard;
    fragColor.a *= STRENGTH;
}
