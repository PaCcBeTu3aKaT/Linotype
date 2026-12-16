package ru.astronika.linotype.client;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** One successful result per session. No disk cache or cross-project reuse.
 * Only bundled backends opt in via the CLI. Fingerprints include all classpath file contents;
 * unreadable, symbolic, overly large or changing inputs bypass the cache. */
public final class SessionCompilerCache implements ClientBackend {
    private static final long LIMIT=256L*1024*1024;
    private static final int FILE_LIMIT=20000;
    private final ClientBackend delegate;
    private String previousKey;
    private ClientCompiler.Result previous;
    private boolean hit;

    public SessionCompilerCache(ClientBackend delegate){this.delegate=Objects.requireNonNull(delegate);}
    @Override public String id(){return delegate.id();}
    public synchronized boolean lastHit(){return hit;}

    @Override public synchronized ClientCompiler.Result compile(Path source)throws IOException{
        hit=false;
        String before=fingerprint(source);
        if(before!=null&&before.equals(previousKey)&&previous!=null){hit=true;return previous;}
        previous=null;previousKey=null;
        var result=delegate.compile(source);
        String after=fingerprint(source);
        if(before!=null&&before.equals(after)&&result.javascript().length()<=8*1024*1024){
            previousKey=before;previous=result;
        }
        return result;
    }

    private String fingerprint(Path source){
        try {
            var hash=new Fingerprint();
            hash.text(delegate.id());hash.text(Runtime.version().toString());
            hash.file(source.toAbsolutePath().normalize());
            String cp=System.getProperty("java.class.path","");
            hash.text(cp);
            for(String item:cp.split(java.util.regex.Pattern.quote(File.pathSeparator),-1)){
                Path path=Path.of(item.isEmpty()?".":item).toAbsolutePath().normalize();
                hash.text(path.toString());
                if(Files.isSymbolicLink(path))return null;
                if(Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS)){
                    try(var walk=Files.walk(path)){
                        var list=walk.limit(FILE_LIMIT+1L).sorted().toList();
                        if(list.size()>FILE_LIMIT)return null;
                        for(var entry:list){
                            if(Files.isSymbolicLink(entry))return null;
                            if(Files.isRegularFile(entry,LinkOption.NOFOLLOW_LINKS))hash.file(entry);
                        }
                    }
                } else hash.file(path);
            }
            return HexFormat.of().formatHex(hash.digest.digest());
        }catch(IOException|RuntimeException ex){return null;}
    }

    private static final class Fingerprint{
        final MessageDigest digest;
        long bytes;
        int files;
        Fingerprint(){
            try{digest=MessageDigest.getInstance("SHA-256");}
            catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}
        }
        void text(String value){
            byte[] data=value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            digest.update(java.nio.ByteBuffer.allocate(4).putInt(data.length).array());digest.update(data);
        }
        void file(Path path)throws IOException{
            if(++files>FILE_LIMIT||Files.isSymbolicLink(path)||!Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Uncacheable input");
            long size=Files.size(path);
            if(size>LIMIT-bytes)throw new IOException("Cache input limit");
            text(path.toString());text(Long.toString(size));
            long read=0;
            try(var in=Files.newInputStream(path)){
                byte[] buffer=new byte[32768];int n;
                while((n=in.read(buffer))!=-1){
                    read+=n;bytes+=n;if(bytes>LIMIT)throw new IOException("Cache input limit");
                    digest.update(buffer,0,n);
                }
            }
            if(read!=size)throw new IOException("Input changed");
        }
    }
}
