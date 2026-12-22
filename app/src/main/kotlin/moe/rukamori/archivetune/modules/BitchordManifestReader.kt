package moe.rukamori.archivetune.modules

import org.json.JSONArray
import org.json.JSONObject

object BitChordManifestReader {

    fun isManifest(json: JSONObject): Boolean {
        val resources = json.optJSONArray("resources") ?: return false
        val hasResources = (0 until resources.length()).any {
            resources.optString(it) in setOf("search", "stream", "metadata")
        }
        return json.optString("id").isNotBlank() &&
            json.optString("name").isNotBlank() &&
            hasResources
    }

    fun read(json: JSONObject, manifestUrl: String): String {
        val rawId = json.getString("id").lowercase()
            .replace(Regex("[^a-z0-9._-]"), ".")
            .trim('.')
            .ifBlank { "bitchord.addon" }
        val id = if (rawId.first().isLetterOrDigit()) rawId else "addon.$rawId"
        val name = json.getString("name")
        val version = json.optString("version", "1.0.0").ifBlank { "1.0.0" }
        val baseUrl = manifestUrl.substringBeforeLast("/manifest.json").trimEnd('/')

        val metadata = JSONObject()
            .put("id", id)
            .put("name", name)
            .put("version", version)
            .put("author", "BitChord Addon")
            .put("description", json.optString("description", "BitChord / Stremio audio addon"))
            .put("capabilities", JSONArray(listOf("searchTracks", "getTrackStreamUrl")))

        if (json.has("settings")) {
            metadata.put("settings", json.get("settings"))
        }
        ModulePackageReader.normalizeSettings(metadata)

        val script = """
            const BASE_URL = ${JSONObject.quote(baseUrl)};

            function parseDuration(raw) {
                if (typeof raw === 'number') return raw > 10000 ? Math.floor(raw / 1000) : raw;
                if (typeof raw === 'string' && raw.includes(':')) {
                    const parts = raw.split(':').map(Number);
                    if (parts.length === 2) return parts[0] * 60 + parts[1];
                    if (parts.length === 3) return parts[0] * 3600 + parts[1] * 60 + parts[2];
                }
                return 0;
            }

            async function requestJson(url) {
                const res = await fetch(url, { headers: { 'Accept': 'application/json' } });
                if (!res || !res.ok) throw new Error('HTTP ' + (res ? res.status : 'ERROR'));
                return typeof res.json === 'function' ? await res.json() : JSON.parse(res.body || res.text || '{}');
            }

            exports.searchTracks = async function(query, context) {
                const q = encodeURIComponent(String(query || '').trim());
                if (!q) return [];
                const endpoints = [
                    BASE_URL + '/catalog/music/top/search=' + q + '.json',
                    BASE_URL + '/search/' + q + '.json',
                    BASE_URL + '/search?q=' + q
                ];
                let data = null;
                for (const url of endpoints) {
                    try {
                        data = await requestJson(url);
                        if (data && (Array.isArray(data.metas) || Array.isArray(data.tracks) || Array.isArray(data.results) || Array.isArray(data))) break;
                    } catch (_) {}
                }
                if (!data) return [];
                const items = data.metas || data.tracks || data.results || (Array.isArray(data) ? data : []);
                return items.map(item => {
                    const artistName = Array.isArray(item.artists)
                        ? item.artists.map(a => a.name || a).join(', ')
                        : (item.artist || item.subtitle || item.description || 'Unknown Artist');
                    const trackId = String(item.id || item.trackId || item.url || '');
                    return {
                        id: trackId,
                        title: String(item.name || item.title || 'Unknown Title'),
                        artists: [{ id: '', name: String(artistName) }],
                        album: item.album ? { id: String(item.album.id || ''), name: String(item.album.name || item.album) } : undefined,
                        duration: parseDuration(item.duration || item.length),
                        thumbnail: item.poster || item.thumbnail || item.cover || item.artwork || ''
                    };
                }).filter(t => t.id);
            };

            exports.getTrackStreamUrl = async function(track, context) {
                const trackId = encodeURIComponent(String(typeof track === 'string' ? track : (track && track.id ? track.id : '')));
                const quality = (context && context.settings && context.settings.quality) ? encodeURIComponent(context.settings.quality) : '';
                const endpoints = [
                    BASE_URL + '/stream/music/' + trackId + '.json' + (quality ? '?quality=' + quality : ''),
                    BASE_URL + '/stream/' + trackId + '.json'
                ];
                for (const url of endpoints) {
                    try {
                        const data = await requestJson(url);
                        const streams = data.streams || (data.url ? [data] : (Array.isArray(data) ? data : []));
                        const first = streams.find(s => s && s.url);
                        if (first) {
                            return {
                                url: first.url,
                                headers: first.behaviorHints && first.behaviorHints.proxyHeaders && first.behaviorHints.proxyHeaders.request
                                    ? first.behaviorHints.proxyHeaders.request
                                    : (first.headers || {})
                            };
                        }
                    } catch (_) {}
                }
                throw new Error('No playable stream found');
            };
        """.trimIndent()

        return """
            return (function() {
                const module = {exports: {}};
                const exports = module.exports;
                (function() {
            $script
                })();
                const provider = module.exports;
                const metadata = JSON.parse(${JSONObject.quote(metadata.toString())});
                return Object.assign(provider, {
                    id: metadata.id,
                    name: metadata.name,
                    version: metadata.version,
                    author: metadata.author || '',
                    description: metadata.description || '',
                    labels: metadata.labels || [],
                    tags: metadata.tags || [],
                    settings: metadata.settings || {},
                    displayName: metadata.displayName || '',
                    homepage: metadata.homepage || '',
                    repository: metadata.repository || '',
                    license: metadata.license || '',
                    type: metadata.type || [],
                    minAppVersion: metadata.minAppVersion || '',
                    requiredRuntimeFeatures: metadata.requiredRuntimeFeatures || [],
                    iconBase64: metadata.iconBase64 || ''
                });
            })();
        """.trimIndent()
    }
}
