for((i=1;i<=$1;i++))
do
  TEST=`ls /home/vrama/bin/eclipse/workspace/Panoply/folder4|grep negsem|wc -l`
  while(($TEST == 0))
    do
      sleep 2
      TEST=`ls /home/vrama/bin/eclipse/workspace/Panoply/folder4|grep negsem|wc -l`
    done
  rm /home/vrama/bin/eclipse/workspace/Panoply/folder4/negsem
  java -ea -Djava.library.path=/usr/local/lib/pl-5.6.17/lib/i686-linux/ panoply.sphere.Sphere eth0
done
