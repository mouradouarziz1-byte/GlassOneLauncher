package it.mourad.arabiatv;

import java.net.URI;
import java.text.Normalizer;
import java.util.Locale;

/** Plain Java model, independently tested without Android. */
public final class Channel {
    public final String id, name, arabic, country, category, official, stream, backup, access;
    public Channel(String id, String name, String arabic, String country, String category, String official, String stream) {
        this(id,name,arabic,country,category,official,stream,"","");
    }
    /** backup: second page of the broadcaster. access: known limit of the page (account, geo, none, language) or empty. */
    public Channel(String id, String name, String arabic, String country, String category, String official, String stream, String backup, String access) {
        this.backup=backup; this.access=access;
        this.id=id; this.name=name; this.arabic=arabic; this.country=country;
        this.category=category; this.official=official; this.stream=stream;
    }
    private String searchText;
    public boolean matches(String query) { return matchesNormalized(normalize(query)); }
    /** For filtering long lists: the caller normalizes the query once, the channel caches its own text. */
    public boolean matchesNormalized(String query) {
        if(searchText==null)searchText=normalize(name+" "+arabic+" "+country+" "+category);
        return searchText.contains(query);
    }
    public static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replaceAll("[\\p{M}ـ]", "").replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي')
            .toLowerCase(Locale.ROOT).trim();
    }
    public static boolean isHttps(String text) {
        try {
            URI uri = new URI(text);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null
                && !uri.getHost().isEmpty() && uri.getUserInfo()==null && uri.getPort()!=0;
        } catch (Exception error) { return false; }
    }
}
