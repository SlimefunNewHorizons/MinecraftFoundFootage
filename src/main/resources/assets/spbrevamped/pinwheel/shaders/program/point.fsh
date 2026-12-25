#include veil:deferred_utils
#include veil:color_utilities
#include veil:light
#include spb-revamped:shadows
#include spb-revamped:common
#include veil:camera
#include veil:material

in vec3 lightPos;
in vec3 lightColor;
in float radius;

uniform sampler2D AlbedoSampler;
uniform sampler2D NormalSampler;
uniform sampler2D DiffuseDepthSampler;
uniform sampler2D ShadowSampler;


uniform mat4 viewMatrix;
uniform mat4 orthographMatrix;
uniform vec2 ScreenSize;
uniform int ShouldRender;
uniform int InOverWorld;

out vec4 fragColor;


//The level a slide of FUN goes through: where it starts, its size (0 if there is none) and its blocks, see SlideShadows.java
uniform sampler2D SlideBlocks;
uniform vec3 SlideCorner;
uniform vec3 SlideSize;

//Whether one of those blocks is between a place and the light, "way" from it. Goes block by block
bool behindSlideBlock(vec3 from, vec3 way) {
    from -= SlideCorner;
    ivec3 block = ivec3(floor(from));
    ivec3 last = ivec3(floor(from + way));
    ivec3 stepDir = ivec3(sign(way));
    vec3 each = 1.0 / max(abs(way), vec3(0.000001));
    vec3 next = mix(fract(from), 1.0 - fract(from), greaterThan(way, vec3(0.0))) * each;

    for (int i = 0; i < 48 && block != last; i++) {
        if (all(greaterThanEqual(block, ivec3(0))) && all(lessThan(block, ivec3(SlideSize)))) {
            uvec4 column = uvec4(texelFetch(SlideBlocks, block.xz, 0) * 255.0 + 0.5);
            uint bits = column.r | (column.g << 8) | (column.b << 16) | (column.a << 24);
            if (((bits >> block.y) & 1u) == 1u) return true;
        }

        if (next.x < next.y && next.x < next.z) {
            block.x += stepDir.x;
            next.x += each.x;
        } else if (next.y < next.z) {
            block.y += stepDir.y;
            next.y += each.y;
        } else {
            block.z += stepDir.z;
            next.z += each.z;
        }
    }
    return false;
}

float getSign(float num){
    if(num >= 0.0){
        return 1.0;
    } else {
        return -1.0;
    }
}

vec4 setColor(vec4 albedoColor, vec3 normalVS, vec3 offset) {
    vec3 lightDirection = (VeilCamera.ViewMat * vec4(normalize(offset), 0.0)).xyz;
    float diffuse = specialClamp(0.0, 1.0, dot(normalVS, lightDirection));
    diffuse = (diffuse + MINECRAFT_AMBIENT_LIGHT) / (1.0 + MINECRAFT_AMBIENT_LIGHT);
    diffuse *= attenuate_no_cusp(length(offset), radius);

    float reflectivity = 0.1;
    vec3 diffuseColor = diffuse * lightColor;
    return vec4((albedoColor.rgb * diffuseColor * (1.0 - reflectivity) + diffuseColor * reflectivity), albedoColor.a);
}

void main() {
    vec2 screenUv = gl_FragCoord.xy / ScreenSize;

    vec4 albedoColor = texture(AlbedoSampler, screenUv);

    if(albedoColor.a == 0.0) {
        discard;
    }

    float depth = texture(DiffuseDepthSampler, screenUv).r;
    vec3 pos = viewToWorldSpace(viewPosFromDepth(depth, screenUv));
    vec3 normalVS = texture(NormalSampler, screenUv).xyz;
    vec3 worldNormal = viewToWorldSpaceDirection(normalVS);
    vec3 offset = lightPos - pos;

    vec4 color = setColor(albedoColor, normalVS, offset);
    #ifdef SHADOWS
        if (SlideSize.x > 0.0 && length(offset) < radius && behindSlideBlock(pos + 0.02 * worldNormal, offset - 0.02 * worldNormal)) {
            color = vec4(vec3(0.0), 1.0);
        }

        if(ShouldRender == 1) {
            vec3 tangent = normalize(cross(worldNormal, normalize(vec3(1.0))));
            vec3 bitangent = normalize(cross(worldNormal, tangent));

            mat3 TBN = mat3(tangent, bitangent, worldNormal);
            TBN = transpose(TBN);

            bool heightChecks = pos.y > 30.6 || pos.y < -19.5 || lightPos.y < 20.5;
            if(InOverWorld == 1){
                heightChecks = false;
            }

            //If the pixel isn't in range, there's no point in doing any calculations
            if(abs(length(offset)) > radius || heightChecks){
                fragColor = color;
                return;
            }


            vec3 offsetPos = vec3(pos.x + (0.009 * worldNormal.r), pos.y + (0.009 * worldNormal.g), pos.z + (0.009 * worldNormal.b));

            vec3 normalRayOffset = vec3((hash22(screenUv * 453.346) * 2.0 - 1.0) * 0.01, 0.0);
            normalRayOffset = (normalRayOffset * TBN) + offsetPos;

            bool hit = ddaRayMarch(offset, normalRayOffset, viewMatrix, orthographMatrix, ShadowSampler);
            if(hit){
                color = vec4(vec3(0.0), 1.0);
            }
        }
    #endif

    fragColor = color;

}