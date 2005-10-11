package panoply.security;

public class UniqueID implements java.io.Serializable {
        /**
     * 
     */
    private static final long serialVersionUID = 3617851975912272177L;

        private java.rmi.dgc.VMID vmID = null;

        //create a sphere VMID when the class is loaded
        //this will be unique to the VM instance
        private static java.rmi.dgc.VMID sphereVMID = new java.rmi.dgc.VMID();

        /**
         * Creates a new UniqueID
         */
        public UniqueID() {
            vmID = new java.rmi.dgc.VMID();
        }

        //return the static sphere VMID
        public static java.rmi.dgc.VMID getSphereVMID() {
            return sphereVMID;
        }

        //export a string representation (used for keys)
        public String toString() {
            return vmID.toString();
        }

        //override equality operator
        public boolean equals(Object o) {
            if (o instanceof UniqueID) {
                return (vmID.equals(((UniqueID) o).vmID));
            } else {
                return false;
            }
        }
}

