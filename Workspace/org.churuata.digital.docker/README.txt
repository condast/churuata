#prepare LINUX
- select linux distro in transip and install with minimum options
-IN PuTTY
    - apt update
    - apt install sudo
    - usermod -aG sudo <username>
    - id <username>
-LOGOUT RECONNECT
    - sudo whoami   => answer root
    - sudo apt update
    - sudo apt full-upgrade
    - cat /etc/os-release
    
    #Install Docker
    - sudo apt install -y ca-certificates curl
    - sudo install -m 0755 -d /etc/apt/keyrings
    - sudo curl -fsSL https://download.docker.com/linux/debian/gpg \ -o /etc/apt/keyrings/docker.asc
    - sudo chmod a+r /etc/apt/keyrings/docker.asc
    
    - sudo tee /etc/apt/sources.list.d/docker.sources > /dev/null 
      <<EOF Types: deb
        URIs: https://download.docker.com/linux/debian
        Suites: trixie
        Components: stable
        Architectures: $(dpkg --print-architecture)
        Signed-By: /etc/apt/keyrings/docker.asc
        EOF   
     - sudo apt update
     - sudo apt install -y \
        docker-ce \
        docker-ce-cli \
        containerd.io \
        docker-buildx-plugin \
        docker-compose-plugin
    - sudo systemctl is-active docker
    - docker --version
    - docker compose version
    - sudo docker run --rm hello-world
    
    #IN CASE OF SSH Problems
    - sudo ssh-keygen -lf /etc/ssh/ssh_host_ecdsa_key.pub
    
    #Set up connection to docker:
    - docker ps
    - sudo usermod -aG docker <username>
    -  #(Powershell)
        - ssh condast@www.condast.com
        - ssh -N -o ExitOnForwardFailure=yes -L 127.0.0.1:23750:/var/run/docker.sock condast@www.condast.com
        
        #Generate SSH key:
        - ssh-keygen -t ed25519 -f "$env:USERPROFILE\.ssh\id_ed25519" -C "condast-eclipse"
        - Get-Content "$env:USERPROFILE\.ssh\id_ed25519.pub" | ssh condast@www.condast.com "umask 077; mkdir -p ~/.ssh; cat >> ~/.ssh/authorized_keys"
        - ssh -o PreferredAuthentications=publickey -o PasswordAuthentication=no condast@www.condast.com
        
        #set up SSH for external tools (Powershell admin):
        - Set-Service ssh-agent -StartupType Automatic
        - Start-Service ssh-agent
        
    
    


# Build Docker
docker-compose build

#Run the Docker Compose file
# See: https://www.hostinger.com/tutorials/run-docker-wordpress
docker-compose up -d