package net.lax1dude.eaglercraft.opengl.ext.dynamiclights;

/**
 * Built-in copy of the dynamic lights shaders, used when the asset bundle
 * (EPK) doesn't contain them, for example if it was built before the shaders
 * were added. Keep in sync with assets/eagler/glsl/dynamiclights/.
 */
class DynamicLightsShaderSources {

	static final String CORE_VSH =
		"#line 2\n" +
		"\n" +
		"/*\n" +
		" * Copyright (c) 2022-2024 lax1dude. All Rights Reserved.\n" +
		" * \n" +
		" * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND\n" +
		" * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED\n" +
		" * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.\n" +
		" * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,\n" +
		" * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT\n" +
		" * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR\n" +
		" * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,\n" +
		" * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)\n" +
		" * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE\n" +
		" * POSSIBILITY OF SUCH DAMAGE.\n" +
		" * \n" +
		" */\n" +
		"\n" +
		"in vec3 a_position3f;\n" +
		"\n" +
		"#if defined(COMPILE_ENABLE_TEX_GEN) || defined(COMPILE_ENABLE_FOG)\n" +
		"#define _COMPILE_VARYING_POSITION\n" +
		"#endif\n" +
		"\n" +
		"#ifdef _COMPILE_VARYING_POSITION\n" +
		"out vec4 v_position4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_TEX_GEN\n" +
		"out vec3 v_objectPosition3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_TEXTURE_ATTRIB\n" +
		"in vec2 a_texture2f;\n" +
		"out vec2 v_texture2f;\n" +
		"uniform mat4 u_textureMat4f01;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_COLOR_ATTRIB\n" +
		"in vec4 a_color4f;\n" +
		"out vec4 v_color4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_NORMAL_ATTRIB\n" +
		"in vec4 a_normal4f;\n" +
		"out vec3 v_normal3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_LIGHTMAP_ATTRIB\n" +
		"in vec2 a_lightmap2f;\n" +
		"out vec2 v_lightmap2f;\n" +
		"uniform mat4 u_textureMat4f02;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_LIGHTMAP\n" +
		"out float v_dynamicLight1f;\n" +
		"#endif\n" +
		"\n" +
		"uniform mat4 u_modelviewMat4f;\n" +
		"uniform mat4 u_projectionMat4f;\n" +
		"uniform mat4 u_inverseViewMatrix4f;\n" +
		"\n" +
		"#define TEX_MAT3(mat4In) mat3(mat4In[0].xyw,mat4In[1].xyw,mat4In[3].xyw)\n" +
		"\n" +
		"layout(std140) uniform u_chunkLightingData {\n" +
		"	mediump uvec2 u_dynamicLightOffsetCount2i;\n" +
		"	mediump int _paddingA_;\n" +
		"	mediump int _paddingB_;\n" +
		"	mediump uvec4 u_dynamicLightArray[4];\n" +
		"};\n" +
		"\n" +
		"void main() {\n" +
		"#ifdef COMPILE_ENABLE_TEX_GEN\n" +
		"	v_objectPosition3f = a_position3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifndef _COMPILE_VARYING_POSITION\n" +
		"	vec4 v_position4f;\n" +
		"#endif\n" +
		"\n" +
		"	v_position4f = u_modelviewMat4f * vec4(a_position3f, 1.0);\n" +
		"\n" +
		"#ifdef COMPILE_TEXTURE_ATTRIB\n" +
		"	vec3 v_textureTmp3f = TEX_MAT3(u_textureMat4f01) * vec3(a_texture2f, 1.0);\n" +
		"	v_texture2f = v_textureTmp3f.xy / v_textureTmp3f.z;\n" +
		"#endif\n" +
		"	\n" +
		"#ifdef COMPILE_COLOR_ATTRIB\n" +
		"	v_color4f = a_color4f;\n" +
		"#endif\n" +
		"	\n" +
		"#ifdef COMPILE_NORMAL_ATTRIB\n" +
		"	v_normal3f = normalize(mat3(u_modelviewMat4f) * a_normal4f.xyz);\n" +
		"#endif\n" +
		"	\n" +
		"#ifdef COMPILE_LIGHTMAP_ATTRIB\n" +
		"	vec3 v_lightmapTmp3f = TEX_MAT3(u_textureMat4f02) * vec3(a_lightmap2f, 1.0);\n" +
		"	v_lightmap2f = v_lightmapTmp3f.xy / v_lightmapTmp3f.z;\n" +
		"#endif\n" +
		"	\n" +
		"	gl_Position = u_projectionMat4f * v_position4f;\n" +
		"	\n" +
		"#ifdef COMPILE_ENABLE_LIGHTMAP\n" +
		"	float blockLight = 0.0;\n" +
		"	\n" +
		"	vec4 dlight;\n" +
		"	uvec4 dlighti1, dlighti2;\n" +
		"	if(u_dynamicLightOffsetCount2i.y > 0u) {\n" +
		"		vec3 dlightOffset = vec3(ivec3(\n" +
		"			int(u_dynamicLightOffsetCount2i.x << 16),\n" +
		"			int(u_dynamicLightOffsetCount2i.x << 8),\n" +
		"			int(u_dynamicLightOffsetCount2i.x)\n" +
		"		) >> 24);\n" +
		"		vec4 worldPosition4f = u_inverseViewMatrix4f * v_position4f;\n" +
		"		worldPosition4f.xyz = worldPosition4f.xyz / worldPosition4f.w + dlightOffset;\n" +
		"		for(uint i = 0u; i < 4u; ++i) {\n" +
		"			dlighti1 = u_dynamicLightArray[i];\n" +
		"			dlighti2 = dlighti1 << 16;\n" +
		"			\n" +
		"			dlight = vec4(ivec4(ivec2(dlighti2.xy), ivec2(dlighti1.xy)) >> 16) * 0.0009765923;\n" +
		"			dlight.xyz = dlight.xyz - worldPosition4f.xyz;\n" +
		"			blockLight = max((dlight.w - length(dlight.xyz)) * 0.066667, blockLight);\n" +
		"			if(i * 2u + 1u >= u_dynamicLightOffsetCount2i.y) {\n" +
		"				break;\n" +
		"			}\n" +
		"			\n" +
		"			dlight = vec4(ivec4(ivec2(dlighti2.zw), ivec2(dlighti1.zw)) >> 16) * 0.0009765923;\n" +
		"			dlight.xyz = dlight.xyz - worldPosition4f.xyz;\n" +
		"			blockLight = max((dlight.w - length(dlight.xyz)) * 0.066667, blockLight);\n" +
		"			if(i * 2u + 2u >= u_dynamicLightOffsetCount2i.y) {\n" +
		"				break;\n" +
		"			}\n" +
		"		}\n" +
		"	}\n" +
		"	\n" +
		"	v_dynamicLight1f = blockLight;\n" +
		"#endif\n" +
		"}\n" +
		"";

	static final String CORE_FSH =
		"#line 2\n" +
		"\n" +
		"/*\n" +
		" * Copyright (c) 2022-2024 lax1dude. All Rights Reserved.\n" +
		" * \n" +
		" * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND\n" +
		" * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED\n" +
		" * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.\n" +
		" * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,\n" +
		" * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT\n" +
		" * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR\n" +
		" * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,\n" +
		" * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)\n" +
		" * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE\n" +
		" * POSSIBILITY OF SUCH DAMAGE.\n" +
		" * \n" +
		" */\n" +
		"\n" +
		"#if defined(COMPILE_ENABLE_TEX_GEN) || defined(COMPILE_ENABLE_FOG)\n" +
		"in vec4 v_position4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_TEXTURE_ATTRIB\n" +
		"in vec2 v_texture2f;\n" +
		"#endif\n" +
		"\n" +
		"uniform vec4 u_color4f;\n" +
		"\n" +
		"#ifdef COMPILE_BLEND_ADD\n" +
		"uniform vec4 u_colorBlendSrc4f;\n" +
		"uniform vec4 u_colorBlendAdd4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_COLOR_ATTRIB\n" +
		"in vec4 v_color4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_NORMAL_ATTRIB\n" +
		"in vec3 v_normal3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_LIGHTMAP_ATTRIB\n" +
		"in vec2 v_lightmap2f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_TEXTURE2D\n" +
		"uniform sampler2D u_samplerTexture;\n" +
		"#if !defined(COMPILE_TEXTURE_ATTRIB) && !defined(COMPILE_ENABLE_TEX_GEN)\n" +
		"uniform vec2 u_textureCoords01;\n" +
		"#endif\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_LIGHTMAP\n" +
		"uniform sampler2D u_samplerLightmap;\n" +
		"#ifndef COMPILE_LIGHTMAP_ATTRIB\n" +
		"uniform vec2 u_textureCoords02;\n" +
		"#endif\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_ALPHA_TEST\n" +
		"uniform float u_alphaTestRef1f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_MC_LIGHTING\n" +
		"uniform int u_lightsEnabled1i;\n" +
		"uniform vec4 u_lightsDirections4fv[4];\n" +
		"uniform vec3 u_lightsAmbient3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifndef COMPILE_NORMAL_ATTRIB\n" +
		"uniform vec3 u_uniformNormal3f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_FOG\n" +
		"uniform vec4 u_fogParameters4f;\n" +
		"uniform vec4 u_fogColor4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_TEX_GEN\n" +
		"in vec3 v_objectPosition3f;\n" +
		"uniform ivec4 u_texGenPlane4i;\n" +
		"uniform vec4 u_texGenS4f;\n" +
		"uniform vec4 u_texGenT4f;\n" +
		"uniform vec4 u_texGenR4f;\n" +
		"uniform vec4 u_texGenQ4f;\n" +
		"uniform mat4 u_textureMat4f01;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_ANISOTROPIC_FIX\n" +
		"uniform vec2 u_textureAnisotropicFix;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_LIGHTMAP\n" +
		"in float v_dynamicLight1f;\n" +
		"#endif\n" +
		"\n" +
		"layout(location = 0) out vec4 output4f;\n" +
		"\n" +
		"void main() {\n" +
		"\n" +
		"#ifdef COMPILE_COLOR_ATTRIB\n" +
		"	vec4 color = v_color4f * u_color4f;\n" +
		"#else\n" +
		"	vec4 color = u_color4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_TEX_GEN\n" +
		"	vec4 tmpVec4 = vec4(v_objectPosition3f, 1.0);\n" +
		"	vec4 texGenVector;\n" +
		"	texGenVector.x = dot(u_texGenPlane4i.x == 1 ? v_position4f : tmpVec4, u_texGenS4f);\n" +
		"	texGenVector.y = dot(u_texGenPlane4i.y == 1 ? v_position4f : tmpVec4, u_texGenT4f);\n" +
		"	texGenVector.z = dot(u_texGenPlane4i.z == 1 ? v_position4f : tmpVec4, u_texGenR4f);\n" +
		"	texGenVector.w = dot(u_texGenPlane4i.w == 1 ? v_position4f : tmpVec4, u_texGenQ4f);\n" +
		"	texGenVector.xyz = mat4x3(\n" +
		"		u_textureMat4f01[0].xyw,\n" +
		"		u_textureMat4f01[1].xyw,\n" +
		"		u_textureMat4f01[2].xyw,\n" +
		"		u_textureMat4f01[3].xyw\n" +
		"	) * texGenVector;\n" +
		"\n" +
		"	color *= texture(u_samplerTexture, texGenVector.xy / texGenVector.z);\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_ALPHA_TEST\n" +
		"	if(color.a < u_alphaTestRef1f) discard;\n" +
		"#endif\n" +
		"\n" +
		"#else\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_TEXTURE2D\n" +
		"#ifdef COMPILE_TEXTURE_ATTRIB\n" +
		"#ifdef COMPILE_ENABLE_ANISOTROPIC_FIX\n" +
		"	// d3d11 doesn't support GL_NEAREST upscaling with anisotropic\n" +
		"	// filtering enabled, so it needs this stupid fix to 'work'\n" +
		"	vec2 uv = floor(v_texture2f * u_textureAnisotropicFix) + 0.5;\n" +
		"	color *= texture(u_samplerTexture, uv / u_textureAnisotropicFix);\n" +
		"#else\n" +
		"	color *= texture(u_samplerTexture, v_texture2f);\n" +
		"#endif\n" +
		"#else\n" +
		"	color *= texture(u_samplerTexture, u_textureCoords01);\n" +
		"#endif\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_LIGHTMAP\n" +
		"#ifdef COMPILE_LIGHTMAP_ATTRIB\n" +
		"	float blockLight = v_lightmap2f.x;\n" +
		"#else\n" +
		"	float blockLight = u_textureCoords02.x;\n" +
		"#endif\n" +
		"\n" +
		"	blockLight = max(blockLight, v_dynamicLight1f);\n" +
		"\n" +
		"#ifdef COMPILE_LIGHTMAP_ATTRIB\n" +
		"	color *= texture(u_samplerLightmap, vec2(blockLight, v_lightmap2f.y));\n" +
		"#else\n" +
		"	color *= texture(u_samplerLightmap, vec2(blockLight, u_textureCoords02.y));\n" +
		"#endif\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_BLEND_ADD\n" +
		"	color = color * u_colorBlendSrc4f + u_colorBlendAdd4f;\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_ALPHA_TEST\n" +
		"	if(color.a < u_alphaTestRef1f) discard;\n" +
		"#endif\n" +
		"\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_MC_LIGHTING\n" +
		"#ifdef COMPILE_NORMAL_ATTRIB\n" +
		"	vec3 normal = v_normal3f;\n" +
		"#else\n" +
		"	vec3 normal = u_uniformNormal3f;\n" +
		"#endif\n" +
		"	float diffuse = 0.0;\n" +
		"	vec4 light;\n" +
		"#ifdef EAGLER_HAS_GLES_300\n" +
		"	for(int i = 0; i < u_lightsEnabled1i; ++i) {\n" +
		"#else\n" +
		"	for(int i = 0; i < 4; ++i) {\n" +
		"#endif\n" +
		"		light = u_lightsDirections4fv[i];\n" +
		"		diffuse += max(dot(light.xyz, normal), 0.0) * light.w;\n" +
		"#ifndef EAGLER_HAS_GLES_300\n" +
		"		if(i + 1 >= u_lightsEnabled1i) {\n" +
		"			break;\n" +
		"		}\n" +
		"#endif\n" +
		"	}\n" +
		"	color.rgb *= min(u_lightsAmbient3f + vec3(diffuse), 1.0);\n" +
		"#endif\n" +
		"\n" +
		"#ifdef COMPILE_ENABLE_FOG\n" +
		"	vec3 fogPos = v_position4f.xyz / v_position4f.w;\n" +
		"	float dist = sqrt(dot(fogPos, fogPos));\n" +
		"	float fogDensity = u_fogParameters4f.y;\n" +
		"	float fogStart = u_fogParameters4f.z;\n" +
		"	float fogEnd = u_fogParameters4f.w;\n" +
		"	float f = u_fogParameters4f.x > 0.0 ? 1.0 - exp(-fogDensity * dist) :\n" +
		"		(dist - fogStart) / (fogEnd - fogStart);\n" +
		"	color.rgb = mix(color.rgb, u_fogColor4f.rgb, clamp(f, 0.0, 1.0) * u_fogColor4f.a);\n" +
		"#endif\n" +
		"\n" +
		"	output4f = color;\n" +
		"}\n" +
		"";

}
