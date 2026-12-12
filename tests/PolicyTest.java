package in.avi.instaconnect;
public class PolicyTest {
    public static void main(String[] args) {
        assert Policy.reply(true,1,true,1,"Antworten");
        assert Policy.reply(true,1,true,0," Reply ");
        assert !Policy.reply(false,1,true,1,"Reply");
        assert !Policy.reply(true,2,true,1,"Reply");
        assert !Policy.reply(true,0,true,1,"Reply");
        assert !Policy.reply(true,1,false,1,"Reply");
        assert !Policy.reply(true,1,true,0,"Like");
        assert !Policy.reply(true,1,true,2,"Reply");
        assert !Policy.canApprove(false,null,null);
        assert !Policy.canApprove(true,"chat","person");
        assert Policy.canApprove(false,"chat",null);
        assert Policy.canApprove(false,null,"person");
        for(int flags=0;flags<16;flags++){
            boolean result=Policy.canSend((flags&1)>0,(flags&2)>0,(flags&4)>0,100,(flags&8)>0?101:100);
            assert result==(flags==13);
        }
        System.out.println("28 policy checks passed");
    }
}
