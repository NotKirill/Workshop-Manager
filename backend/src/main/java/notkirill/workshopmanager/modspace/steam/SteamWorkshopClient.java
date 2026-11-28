package notkirill.workshopmanager.modspace.steam;

import notkirill.workshopmanager.common.RandomBatches;
import notkirill.workshopmanager.ratelimit.ApiClientConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

import static notkirill.workshopmanager.modspace.steam.SteamJsonUtil.*;

@Component
public class SteamWorkshopClient {
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final int FILE_TYPE_COLLECTION = 2;

    private final SteamProperties properties;
    private final RestClient webApi;

    @Autowired
    public SteamWorkshopClient(SteamProperties properties,
                               @Qualifier(ApiClientConfig.STEAM_WEB_API_CLIENT) RestClient webApi) {
        this.properties = properties;
        this.webApi = webApi;
    }

    public List<SteamPublishedFile> getPublishedFileDetails(List<String> publishedFileIds) {
        List<SteamPublishedFile> result = new ArrayList<>();
        for (List<String> batch : batches(publishedFileIds)) {
            result.addAll(properties.hasWebApiKey() ? getDetailsWithKey(batch)
                                  : withCollectionMembers(getDetailsPublic(batch)));
        }
        return result;
    }

    private List<List<String>> batches(List<String> ids) {
        return RandomBatches.split(
                ids, properties.batchMinSize(), properties.batchMaxSize(),
                ThreadLocalRandom.current()
        );
    }

    private List<SteamPublishedFile> getDetailsWithKey(List<String> ids) {
        JsonNode root = getJson(
                webApi, uri -> {
                    uri.path("/IPublishedFileService/GetDetails/v1/")
                            .queryParam("key", properties.webApiKey())
                            .queryParam("includetags", true)
                            .queryParam("includeadditionalpreviews", true)
                            .queryParam("includechildren", true)
                            .queryParam("includekvtags", true)
                            .queryParam("includevotes", true)
                            .queryParam("includemetadata", true)
                            .queryParam("strip_description_bbcode", false);
                    for (int i = 0; i < ids.size(); i++) {
                        uri.queryParam("publishedfileids[" + i + "]", ids.get(i));
                    }
                    return uri.build();
                }, "GetDetails"
        );
        return parseDetails(root.path("response").path("publishedfiledetails"), ids, this::fromGetDetails);
    }

    private List<SteamPublishedFile> getDetailsPublic(List<String> ids) {
        JsonNode root = postForm("/ISteamRemoteStorage/GetPublishedFileDetails/v1/", "itemcount", ids,
                                 "GetPublishedFileDetails");
        return parseDetails(
                root.path("response").path("publishedfiledetails"), ids,
                this::fromPublishedFileDetails
        );
    }

    private List<SteamPublishedFile> withCollectionMembers(List<SteamPublishedFile> files) {
        List<String> candidates = files.stream()
                .filter(file -> file.isAvailable() && Long.valueOf(0).equals(file.fileSize()))
                .map(SteamPublishedFile::publishedFileId)
                .toList();
        if (candidates.isEmpty()) {
            return files;
        }
        Map<String, JsonNode> members = getCollectionMembers(candidates);
        return files.stream()
                .map(file -> members.containsKey(file.publishedFileId())
                        ? file.asCollection(members.get(file.publishedFileId())) : file)
                .toList();
    }

    private Map<String, JsonNode> getCollectionMembers(List<String> ids) {
        JsonNode root = postForm("/ISteamRemoteStorage/GetCollectionDetails/v1/", "collectioncount", ids,
                                 "GetCollectionDetails");
        Map<String, JsonNode> members = new HashMap<>();
        for (JsonNode node : root.path("response").path("collectiondetails")) {
            String id = text(node, "publishedfileid");
            if (id == null || node.path("result").asInt() != SteamPublishedFile.RESULT_OK) {
                continue;
            }
            ArrayNode children = JSON_MAPPER.createArrayNode();
            for (JsonNode child : node.path("children")) {
                children.addObject()
                        .put("publishedfileid", text(child, "publishedfileid"))
                        .put("sortorder", child.path("sortorder").asInt())
                        .put("file_type", child.path("filetype").asInt());
            }
            members.put(id, sortedChildren(children));
        }
        return members;
    }

    private JsonNode postForm(String path, String countField, List<String> ids, String operation) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add(countField, String.valueOf(ids.size()));
        for (int i = 0; i < ids.size(); i++) {
            form.add("publishedfileids[" + i + "]", ids.get(i));
        }
        String body;
        try {
            body = webApi.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException e) {
            throw failure(operation, e);
        }
        return parse(body, operation);
    }

    private List<SteamPublishedFile> parseDetails(JsonNode details, List<String> requestedIds,
                                                  Function<JsonNode, SteamPublishedFile> mapper) {
        Map<String, SteamPublishedFile> byId = new HashMap<>();
        for (JsonNode node : details) {
            String id = text(node, "publishedfileid");
            if (id == null) {
                continue;
            }
            int result = node.path("result").asInt(SteamPublishedFile.RESULT_FILE_NOT_FOUND);
            byId.put(
                    id, result == SteamPublishedFile.RESULT_OK
                            ? mapper.apply(node) : SteamPublishedFile.unavailable(id, result)
            );
        }
        List<SteamPublishedFile> result = new ArrayList<>();
        for (String id : requestedIds) {
            result.add(byId.getOrDefault(
                    id,
                    SteamPublishedFile.unavailable(id, SteamPublishedFile.RESULT_FILE_NOT_FOUND)
            ));
        }
        return result;
    }

    private SteamPublishedFile fromPublishedFileDetails(JsonNode n) {
        return new SteamPublishedFile(
                text(n, "publishedfileid"),
                SteamPublishedFile.RESULT_OK,
                text(n, "creator"),
                n.path("creator_app_id").asLong(0),
                n.path("consumer_app_id").asLong(0),
                parseLong(text(n, "file_size")),
                text(n, "preview_url"),
                text(n, "title"),
                text(n, "description"),
                epoch(n.path("time_created").asLong(0)),
                epoch(n.path("time_updated").asLong(0)),
                (short) n.path("visibility").asInt(0),
                false,
                n.path("subscriptions").asInt(0),
                n.path("favorited").asInt(0),
                n.path("lifetime_subscriptions").asInt(0),
                n.path("lifetime_favorited").asInt(0),
                tags(n, false),
                (short) 0,
                null,
                null
        );
    }

    private SteamPublishedFile fromGetDetails(JsonNode n) {
        JsonNode votes = n.path("vote_data");
        return new SteamPublishedFile(
                text(n, "publishedfileid"),
                SteamPublishedFile.RESULT_OK,
                text(n, "creator"),
                n.path("creator_appid").asLong(0),
                n.path("consumer_appid").asLong(0),
                parseLong(text(n, "file_size")),
                text(n, "preview_url"),
                text(n, "title"),
                text(n, "file_description"),
                epoch(n.path("time_created").asLong(0)),
                epoch(n.path("time_updated").asLong(0)),
                (short) n.path("visibility").asInt(0),
                n.path("file_type").asInt(0) == FILE_TYPE_COLLECTION,
                n.path("subscriptions").asInt(0),
                n.path("favorited").asInt(0),
                n.path("lifetime_subscriptions").asInt(0),
                n.path("lifetime_favorited").asInt(0),
                tags(n, true),
                (short) n.path("num_children").asInt(0),
                sortedChildren(json(n, "children")),
                new SteamPublishedFile.Details(
                        text(n, "app_name"),
                        text(n, "short_description"),
                        text(n, "preview_file_size"),
                        json(n, "previews"),
                        json(n, "kvtags"),
                        votes.isObject()
                                ? new SteamPublishedFile.Votes(
                                (float) votes.path("score").asDouble(0),
                                votes.path("votes_up").asInt(0), votes.path("votes_down").asInt(0)
                        )
                                : null,
                        n.path("maybe_inappropriate_sex").asBoolean(false),
                        n.path("maybe_inappropriate_violence").asBoolean(false),
                        contentDescriptorIds(n)
                )
        );
    }

    private List<SteamPublishedFile.Tag> tags(JsonNode n, boolean withDisplayNames) {
        List<SteamPublishedFile.Tag> tags = new ArrayList<>();
        for (JsonNode tag : n.path("tags")) {
            String key = text(tag, "tag");
            if (key != null) {
                tags.add(new SteamPublishedFile.Tag(key, withDisplayNames ? text(tag, "display_name") : null));
            }
        }
        return tags;
    }

    private JsonNode sortedChildren(JsonNode children) {
        if (children == null) {
            return null;
        }
        List<JsonNode> sorted = new ArrayList<>();
        children.forEach(sorted::add);
        sorted.sort(Comparator.comparingInt(child -> child.path("sortorder").asInt()));
        ArrayNode result = JSON_MAPPER.createArrayNode();
        sorted.forEach(result::add);
        return result;
    }

    private short[] contentDescriptorIds(JsonNode n) {
        JsonNode ids = n.path("content_descriptorids");
        short[] result = new short[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            result[i] = (short) ids.get(i).asInt();
        }
        return result;
    }
}
