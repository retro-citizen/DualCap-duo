import com.screencap.assistant.ScreenProfile;

public class ScreenProfileTest {
    public static void main(String[] args) {
        for (ScreenProfile p:ScreenProfile.values()) {
            assert ScreenProfile.nativePanel(p.width,p.height)==p;
            assert ScreenProfile.nativePanel(p.height,p.width)==p;
            assert ScreenProfile.resolve("",p.width,p.height)==p;
        }
        assert ScreenProfile.resolve("AYN Thor",0,0).defaultMask==4;
        assert ScreenProfile.resolve("Retroid Pocket Duo",0,0).defaultMask==1;
        assert ScreenProfile.nativePanel(1920,1080)==null;
        assert ScreenProfile.nativePanel(3840,2160)==null;
        System.out.println("PASS Thor and RP Duo native panels, rotation, default masks and external display exclusion");
    }
}