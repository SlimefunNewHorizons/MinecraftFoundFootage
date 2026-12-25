#include veil:material
#include veil:deferred_buffers
#include spb-revamped:sky

uniform sampler2D Sampler0;
uniform sampler2D CloudNoise1;
uniform sampler2D CloudNoise2;

uniform float GameTime;
uniform vec2 ScreenSize;
uniform float sunsetTimer;

in vec3 normal;

void main() {
    vec2 screenUv = gl_FragCoord.xy / ScreenSize;
    vec4 color = vec4(0.0);

    //If inside the screen
    if(screenUv.x >= 0.0 && screenUv.x <= 1.0 && screenUv.y >= 0.0 && screenUv.y <= 1.0) {
        color = getSky(screenUv, sunsetTimer, GameTime, CloudNoise1, CloudNoise2);
    }

    fragAlbedo = vec4(color.rgb, 1.0);
    fragNormal = vec4(normal.rgb, 1.0);
    // Its own number, for vhs/mixed.fsh to tell it from the lamps and the grass (15). From 18 on it would be shaded as a
    // block is. 31 is the sky Sodium could not paint
    fragMaterial = ivec4(14, 0, 0, 1);
    fragLightSampler = vec4(1.0);
    fragLightMap = vec4(10.0);

}


