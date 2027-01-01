// SPDX-License-Identifier: GPL-3.0-only
package com.nuvio.tv.ui.screens.localmerge;

/** Same transition policy used by the experimental player and host regression checks. */
public final class LocalMergeTransaction {
    public enum Recovery { PREVIOUS_MERGED, ORIGINAL, NONE }
    private String active, pending;
    private boolean restoring;
    public boolean busy(){return pending!=null;}
    public String active(){return active;}
    public String pending(){return pending;}
    public boolean begin(String candidate,boolean validated){
        if(!validated||candidate==null||busy()||candidate.equals(active))return false;
        pending=candidate;restoring=false;return true;
    }
    public boolean selected(){
        if(pending==null)return false;
        active=pending;pending=null;restoring=false;return true;
    }
    public Recovery failed(){
        if(pending!=null&&active!=null&&!restoring&&!active.equals(pending)){
            pending=active;restoring=true;return Recovery.PREVIOUS_MERGED;
        }
        if(active!=null||pending!=null){original();return Recovery.ORIGINAL;}
        return Recovery.NONE;
    }
    public void original(){active=null;pending=null;restoring=false;}
}
